import { render, screen } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import axe from "axe-core";
import { MemoryRouter } from "react-router-dom";
import { beforeEach, describe, expect, test } from "vitest";
import App from "@/App";
import AuthProvider from "@/auth/AuthProvider";

function renderLogin() {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter
        initialEntries={["/login"]}
        future={{ v7_startTransition: true, v7_relativeSplatPath: true }}
      >
        <AuthProvider>
          <App />
        </AuthProvider>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}

async function findViolations() {
  const results = await axe.run(document.body, {
    rules: {
      "color-contrast": { enabled: false },
      region: { enabled: false },
    },
  });

  return results.violations.map((violation) => ({
    id: violation.id,
    help: violation.help,
    targets: violation.nodes.map((node) => node.target),
  }));
}

describe("accessibility", () => {
  beforeEach(() => {
    localStorage.clear();
    document.title = "小红薯";
    document.documentElement.lang = "zh-CN";
  });

  test("login page has no axe violations", async () => {
    renderLogin();
    await screen.findByRole("heading", { name: "登录" });

    expect(await findViolations()).toEqual([]);
  });
});
