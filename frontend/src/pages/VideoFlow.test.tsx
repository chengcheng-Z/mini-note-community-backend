import { fireEvent, render, screen } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { setupServer } from "msw/node";
import { MemoryRouter } from "react-router-dom";
import {
  afterAll,
  afterEach,
  beforeAll,
  beforeEach,
  describe,
  expect,
  test,
  vi,
} from "vitest";
import { uploadVideo } from "@/api/files";
import { TOKEN_KEY } from "@/api/session";
import App from "@/App";
import AuthProvider from "@/auth/AuthProvider";
import { resetMockData } from "@/mocks/data";
import { handlers } from "@/mocks/handlers";
import { MOCK_VIDEO_KEY, MOCK_VIDEO_URI } from "@/mocks/upload";

vi.mock("@/api/files", () => ({
  uploadFile: vi.fn(),
  uploadVideo: vi.fn(),
  fetchVideoPlay: vi.fn(async (videoKey: string) => ({
    videoKey,
    playUrl:
      "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
  })),
}));

const server = setupServer(...handlers);
const uploadMock = vi.mocked(uploadVideo);

function renderPublish() {
  localStorage.setItem(TOKEN_KEY, "mock-token");

  return render(
    <QueryClientProvider
      client={
        new QueryClient({
          defaultOptions: {
            queries: { retry: false },
            mutations: { retry: false },
          },
        })
      }
    >
      <MemoryRouter
        initialEntries={["/publish"]}
        future={{ v7_startTransition: true, v7_relativeSplatPath: true }}
      >
        <AuthProvider>
          <App />
        </AuthProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe("video flow", () => {
  beforeAll(() => server.listen({ onUnhandledRequest: "bypass" }));
  beforeEach(() => {
    uploadMock.mockReset();
    uploadMock.mockResolvedValue({
      videoKey: MOCK_VIDEO_KEY,
    });
  });
  afterEach(() => {
    server.resetHandlers();
    resetMockData();
    localStorage.clear();
  });
  afterAll(() => server.close());

  test("uploads a video, publishes it, and plays it on the detail page", async () => {
    renderPublish();
    await screen.findByRole("heading", { name: "发布笔记" });

    fireEvent.click(screen.getByRole("button", { name: "视频" }));
    fireEvent.change(screen.getByLabelText("选择视频"), {
      target: {
        files: [new File(["video"], "clip.mp4", { type: "video/mp4" })],
      },
    });

    expect(await screen.findByText("上传完成")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "发布" }));

    const video = await screen.findByTestId("detail-video");
    expect(video).toHaveAttribute("src", MOCK_VIDEO_URI);
  });
});
