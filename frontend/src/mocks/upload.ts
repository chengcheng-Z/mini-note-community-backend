export const MOCK_VIDEO_URI =
  "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4";

export const MOCK_IMAGE_URI = "/seed/cover-4.jpg";

export const MOCK_VIDEO_KEY = "video/mock/mock-video.mp4";

export function mockUploadUrl(contentType: string): string {
  return contentType.startsWith("video/") ? MOCK_VIDEO_URI : MOCK_IMAGE_URI;
}

export function mockVideoUploadResponse(contentType: string) {
  if (!contentType.startsWith("video/")) {
    return null;
  }

  return {
    videoKey: MOCK_VIDEO_KEY,
  };
}
