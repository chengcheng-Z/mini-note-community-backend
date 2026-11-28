import { ApiError, post, request, UNAUTHORIZED_EVENT } from "./client";
import { clearToken, getToken } from "./session";
import type { ResponseEnvelope } from "./types";

const API_BASE = import.meta.env.VITE_API_BASE ?? "/api";

export type VideoUploadResult = {
  videoKey: string;
};

export type VideoUploadMode = "VOD_AUTH" | "OSS_MULTIPART" | "PRESIGNED_PUT";

export type PresignedPart = {
  partNumber: number;
  url: string;
};

export type UploadedPart = {
  partNumber: number;
  etag: string;
};

export type VideoUploadTicket = {
  videoKey: string;
  provider?: string;
  providerVideoId?: string;
  uploadMode: VideoUploadMode;
  uploadAuth?: string;
  uploadAddress?: string;
  parts?: PresignedPart[];
  uploadId?: string;
  objectKey?: string;
  partSize?: number;
};

export type VideoStatus = {
  videoKey: string;
  status?: string;
  duration?: number;
  coverUrl?: string;
};

export type VideoPlayInfo = {
  videoKey: string;
  playUrl?: string;
  sources?: { quality: string; playUrl: string }[];
  playAuth?: string;
  expireAt?: number;
};

function upload<T>(
  endpoint: string,
  file: File,
  onProgress?: (percent: number) => void,
): Promise<T> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open("POST", `${API_BASE}${endpoint}`);

    const token = getToken();

    if (token) {
      xhr.setRequestHeader("Authorization", `Bearer ${token}`);
    }

    if (file.type) {
      xhr.setRequestHeader("X-File-Type", file.type);
    }

    xhr.upload.addEventListener("progress", (event) => {
      if (event.lengthComputable) {
        onProgress?.(Math.round((event.loaded / event.total) * 100));
      }
    });

    xhr.addEventListener("load", () => {
      if (xhr.status === 401) {
        clearToken();
        window.dispatchEvent(new Event(UNAUTHORIZED_EVENT));
        reject(new ApiError("登录已失效，请重新登录", undefined, 401));
        return;
      }

      try {
        const payload = JSON.parse(xhr.responseText) as ResponseEnvelope<
          T | null
        >;

        if (!payload.success || payload.data === null || payload.data === undefined) {
          reject(new ApiError(payload.message ?? "上传失败"));
          return;
        }

        resolve(payload.data);
      } catch {
        reject(new ApiError("上传失败，请稍后重试", undefined, xhr.status));
      }
    });

    xhr.addEventListener("error", () => {
      reject(new ApiError("网络异常，上传失败"));
    });

    const formData = new FormData();
    formData.append("file", file);
    xhr.send(formData);
  });
}

export function uploadFile(
  file: File,
  onProgress?: (percent: number) => void,
): Promise<string> {
  return upload<string>("/file/upload", file, onProgress);
}

export function initVideoUpload(input: {
  fileName: string;
  fileSize: number;
  contentType: string;
  fileHash: string;
}): Promise<VideoUploadTicket> {
  return post<VideoUploadTicket>("/file/video/upload/init", input);
}

export function refreshVideoUpload(videoKey: string): Promise<VideoUploadTicket> {
  return post<VideoUploadTicket>("/file/video/upload/refresh", { videoKey });
}

export function completeVideoUpload(input: {
  videoKey: string;
  uploadId?: string;
  parts?: UploadedPart[];
}): Promise<VideoStatus> {
  return post<VideoStatus>("/file/video/upload/complete", input);
}

export function fetchVideoPlay(videoKey: string): Promise<VideoPlayInfo> {
  return post<VideoPlayInfo>("/file/video/play", { videoKey });
}

export function getVideoStatus(videoKey: string): Promise<VideoStatus> {
  return request<VideoStatus>(
    `/file/video/status?videoKey=${encodeURIComponent(videoKey)}`,
    { method: "GET" },
  );
}

async function waitForVideoReady(videoKey: string): Promise<void> {
  const deadline = Date.now() + 30 * 60 * 1000;
  let lastStatus: string | undefined;

  while (Date.now() < deadline) {
    const result = await getVideoStatus(videoKey);
    lastStatus = result.status;

    if (lastStatus === "READY") {
      return;
    }

    if (lastStatus === "FAILED") {
      throw new ApiError("视频转码失败，请重新上传");
    }

    await new Promise((resolve) => window.setTimeout(resolve, 2000));
  }

  throw new ApiError(
    `视频转码超时${lastStatus ? `（${lastStatus}）` : ""}，请稍后重试`,
  );
}

function videoFingerprint(file: File): string {
  return `${file.name}:${file.size}:${file.lastModified}`;
}

function putByXhr(
  url: string,
  body: Blob,
  contentType?: string,
  onProgress?: (percent: number) => void,
): Promise<void> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open("PUT", url);

    if (contentType) {
      xhr.setRequestHeader("Content-Type", contentType);
    }

    xhr.upload.addEventListener("progress", (event) => {
      if (event.lengthComputable) {
        onProgress?.(Math.round((event.loaded / event.total) * 100));
      }
    });

    xhr.addEventListener("load", () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        resolve();
        return;
      }
      reject(new ApiError("视频上传失败", undefined, xhr.status));
    });

    xhr.addEventListener("error", () => {
      reject(new ApiError("网络异常，上传失败"));
    });

    xhr.send(body);
  });
}

async function uploadToVod(
  ticket: VideoUploadTicket,
  file: File,
  fingerprint: string,
  onProgress?: (percent: number) => void,
): Promise<void> {
  const address = JSON.parse(ticket.uploadAddress ?? "{}") as {
    Region?: string;
    Endpoint?: string;
    Bucket?: string;
    ObjectKey?: string;
  };
  const auth = JSON.parse(ticket.uploadAuth ?? "{}") as {
    AccessKeyId?: string;
    AccessKeySecret?: string;
    SecurityToken?: string;
  };

  if (!address.Bucket || !address.ObjectKey) {
    throw new ApiError("上传凭证无效，请重试");
  }

  const { default: OSS } = await import("ali-oss");
  const client = new OSS({
    region: address.Region,
    endpoint: address.Endpoint,
    bucket: address.Bucket,
    accessKeyId: auth.AccessKeyId,
    accessKeySecret: auth.AccessKeySecret,
    stsToken: auth.SecurityToken,
    secure: true,
  });

  const checkpointKey = `xh:video-upload:${fingerprint}`;
  const saved = localStorage.getItem(checkpointKey);
  const checkpoint = saved ? (JSON.parse(saved) as unknown) : undefined;

  await client.multipartUpload(address.ObjectKey, file, {
    checkpoint,
    partSize: ticket.partSize && ticket.partSize > 0 ? ticket.partSize : 1024 * 1024,
    progress: (percent, nextCheckpoint) => {
      onProgress?.(Math.round(percent * 100));
      if (nextCheckpoint) {
        localStorage.setItem(checkpointKey, JSON.stringify(nextCheckpoint));
      }
    },
  });

  localStorage.removeItem(checkpointKey);
}


type UploadCheckpoint = {
  videoKey: string;
  uploadId?: string;
  done: number[];
};

function loadCheckpoint(key: string): UploadCheckpoint | undefined {
  try {
    const raw = localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as UploadCheckpoint) : undefined;
  } catch {
    return undefined;
  }
}

async function uploadPartWithRefresh(
  ticket: VideoUploadTicket,
  part: PresignedPart,
  chunk: Blob,
  checkpointKey: string,
  done: Set<number>,
): Promise<void> {
  let current = part;

  for (let attempt = 0; attempt < 2; attempt++) {
    try {
      await putByXhr(current.url, chunk, "application/octet-stream");
      done.add(current.partNumber);
      localStorage.setItem(
        checkpointKey,
        JSON.stringify({
          videoKey: ticket.videoKey,
          uploadId: ticket.uploadId,
          done: [...done],
        }),
      );
      return;
    } catch (error) {
      if (attempt === 0 && error instanceof ApiError && error.status === 403) {
        const fresh = await refreshVideoUpload(ticket.videoKey);
        const next = fresh.parts?.find(
          (item) => item.partNumber === current.partNumber,
        );

        if (next) {
          current = next;
          ticket.parts = fresh.parts;
          ticket.uploadId = fresh.uploadId ?? ticket.uploadId;
          continue;
        }
      }

      throw error;
    }
  }
}

async function uploadOssMultipart(
  ticket: VideoUploadTicket,
  file: File,
  checkpointKey: string,
  onProgress?: (percent: number) => void,
): Promise<void> {
  const parts = ticket.parts ?? [];
  const partSize = ticket.partSize && ticket.partSize > 0 ? ticket.partSize : 5 * 1024 * 1024;
  const saved = loadCheckpoint(checkpointKey);
  const done = new Set<number>(
    saved &&
      saved.videoKey === ticket.videoKey &&
      saved.uploadId === ticket.uploadId
      ? saved.done
      : [],
  );

  let uploadedBytes = 0;

  for (const partNumber of done) {
    const start = (partNumber - 1) * partSize;
    const end = Math.min(start + partSize, file.size);
    uploadedBytes += Math.max(0, end - start);
  }

  onProgress?.(Math.round((uploadedBytes / Math.max(file.size, 1)) * 100));

  for (const part of parts) {
    if (done.has(part.partNumber)) {
      continue;
    }

    const start = (part.partNumber - 1) * partSize;
    const end = Math.min(start + partSize, file.size);
    const chunk = file.slice(start, end);

    await uploadPartWithRefresh(ticket, part, chunk, checkpointKey, done);
    uploadedBytes += chunk.size;
    onProgress?.(Math.round((uploadedBytes / Math.max(file.size, 1)) * 100));
  }

  localStorage.removeItem(checkpointKey);
}

/**
 * 视频上传：init -> 直传 -> complete。
 * MinIO 走预签名 PUT，阿里云 VOD 走 ali-oss 分片续传。
 */
export async function uploadVideo(
  file: File,
  onProgress?: (percent: number) => void,
): Promise<VideoUploadResult> {
  const fingerprint = videoFingerprint(file);
  const checkpointKey = `xh:video-upload:${fingerprint}`;
  const saved = loadCheckpoint(checkpointKey);

  let ticket: VideoUploadTicket;

  if (saved?.videoKey) {
    try {
      ticket = await refreshVideoUpload(saved.videoKey);
    } catch {
      ticket = await initVideoUpload({
        fileName: file.name,
        fileSize: file.size,
        contentType: file.type,
        fileHash: fingerprint,
      });
    }
  } else {
    ticket = await initVideoUpload({
      fileName: file.name,
      fileSize: file.size,
      contentType: file.type,
      fileHash: fingerprint,
    });
  }

  if (ticket.uploadMode === "PRESIGNED_PUT") {
    const part = ticket.parts?.[0];
    if (!part) {
      throw new ApiError("上传地址缺失，请重试");
    }
    await putByXhr(part.url, file, file.type, onProgress);
    const status = await completeVideoUpload({
      videoKey: ticket.videoKey,
      uploadId: ticket.uploadId,
      parts: [{ partNumber: 1, etag: "" }],
    });

    if (status.status !== "READY") {
      await waitForVideoReady(ticket.videoKey);
    }

    return { videoKey: ticket.videoKey };
  }

  if (ticket.uploadMode === "VOD_AUTH") {
    await uploadToVod(ticket, file, fingerprint, onProgress);
    await completeVideoUpload({ videoKey: ticket.videoKey, uploadId: ticket.uploadId });
    await waitForVideoReady(ticket.videoKey);
    localStorage.removeItem(checkpointKey);
    return { videoKey: ticket.videoKey };
  }

  if (ticket.uploadMode === "OSS_MULTIPART") {
    await uploadOssMultipart(ticket, file, checkpointKey, onProgress);
    const status = await completeVideoUpload({
      videoKey: ticket.videoKey,
      uploadId: ticket.uploadId,
      parts: [],
    });

    if (status.status !== "READY") {
      await waitForVideoReady(ticket.videoKey);
    }

    localStorage.removeItem(checkpointKey);
    return { videoKey: ticket.videoKey };
  }

  throw new ApiError("暂不支持的上传方式");
}
