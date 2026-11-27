import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { BrowserRouter } from "react-router-dom";
import App from "@/App";
import AuthProvider from "@/auth/AuthProvider";
import { enableMocking } from "@/mocks/enableMocking";
import "@/styles/global.css";

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

function renderApp() {
  createRoot(document.getElementById("root")!).render(
    <StrictMode>
      <QueryClientProvider client={queryClient}>
        <BrowserRouter
          future={{ v7_startTransition: true, v7_relativeSplatPath: true }}
        >
          <AuthProvider>
            <App />
          </AuthProvider>
        </BrowserRouter>
      </QueryClientProvider>
    </StrictMode>,
  );
}

function showMockError() {
  const root = document.getElementById("root");

  if (!root) {
    return;
  }

  root.textContent = "";

  const wrapper = document.createElement("div");
  wrapper.style.padding = "48px 24px";
  wrapper.style.textAlign = "center";
  wrapper.style.color = "#888";
  wrapper.style.fontFamily = "sans-serif";

  const message = document.createElement("p");
  message.textContent = "演示数据启动失败，请刷新页面重试。";
  wrapper.append(message);

  const button = document.createElement("button");
  button.type = "button";
  button.textContent = "重新加载";
  button.style.padding = "8px 20px";
  button.style.border = "none";
  button.style.borderRadius = "999px";
  button.style.background = "#ff2442";
  button.style.color = "#fff";
  button.style.cursor = "pointer";
  button.onclick = () => window.location.reload();
  wrapper.append(button);

  root.append(wrapper);
}

enableMocking().then(renderApp).catch((error: unknown) => {
  console.error("Mock 服务启动失败", error);
  showMockError();
});
