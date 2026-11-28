import { ApiError, UNAUTHORIZED_EVENT } from "./client";
import { clearToken, getToken } from "./session";
import type { ResponseEnvelope } from "./types";

const API_BASE = import.meta.env.VITE_API_BASE ?? "/api";

export type VideoUploadResult = {
  videoKey: string;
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

export function uploadVideo(
  file: File,
  onProgress?: (percent: number) => void,
): Promise<VideoUploadResult> {
  return upload<VideoUploadResult>("/file/upload/video", file, onProgress);
}
