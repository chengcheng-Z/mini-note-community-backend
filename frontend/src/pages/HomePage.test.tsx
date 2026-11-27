import { fireEvent, render, screen, within } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { HttpResponse, http } from "msw";
import { setupServer } from "msw/node";
import { MemoryRouter } from "react-router-dom";
import { afterAll, afterEach, beforeAll, describe, expect, test } from "vitest";
import App from "@/App";
import AuthProvider from "@/auth/AuthProvider";
import { resetMockData } from "@/mocks/data";
import { handlers } from "@/mocks/handlers";

const server = setupServer(...handlers);

function renderHome(path = "/") {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter
        initialEntries={[path]}
        future={{ v7_startTransition: true, v7_relativeSplatPath: true }}
      >
        <AuthProvider>
          <App />
        </AuthProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

describe("HomePage", () => {
  beforeAll(() => server.listen({ onUnhandledRequest: "bypass" }));
  afterEach(() => {
    server.resetHandlers();
    resetMockData();
    localStorage.clear();
  });
  afterAll(() => server.close());

  test("renders the feed cards from the api", async () => {
    renderHome();

    expect(
      await screen.findByText("周末去山里走了走，空气好到不想回城"),
    ).toBeInTheDocument();
    expect(await screen.findAllByRole("article")).toHaveLength(10);
  });

  test("shows an error state with retry when the feed fails", async () => {
    server.use(
      http.post("*/api/note/feed", () =>
        HttpResponse.json({
          success: false,
          message: "内容加载失败",
          errorCode: "MOCK-FEED",
        }),
      ),
    );
    renderHome();

    expect(await screen.findByText("内容加载失败")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "重试" })).toBeInTheDocument();
  });

  test("filters the feed to videos from the sidebar", async () => {
    renderHome();

    expect(screen.getByRole("link", { name: "视频" })).toHaveAttribute(
      "href",
      "/?type=video",
    );
    fireEvent.click(screen.getByRole("link", { name: "视频" }));

    const articles = await screen.findAllByRole("article");
    expect(screen.getAllByTestId("note-duration")).toHaveLength(
      articles.length,
    );
    expect(screen.getByRole("link", { name: "视频" })).toHaveAttribute(
      "aria-current",
      "page",
    );
  });

  test("shows the messages entry in the sidebar", () => {
    renderHome();

    const sidebar = screen.getByRole("complementary", { name: "侧边导航" });

    expect(within(sidebar).getByRole("link", { name: "消息" })).toHaveAttribute(
      "href",
      "/messages",
    );
  });

  test("removes the live entry", async () => {
    renderHome("/?type=live");

    expect(await screen.findAllByRole("article")).not.toHaveLength(0);
    expect(screen.queryByText("直播功能准备中")).not.toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "直播" })).not.toBeInTheDocument();
  });
});
