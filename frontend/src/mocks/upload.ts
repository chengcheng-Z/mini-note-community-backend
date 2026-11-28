export const MOCK_VIDEO_URI =
  "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4";

export const MOCK_IMAGE_URI = "/seed/cover-4.jpg";

export function mockUploadUrl(contentType: string): string {
  return contentType.startsWith("video/") ? MOCK_VIDEO_URI : MOCK_IMAGE_URI;
}
