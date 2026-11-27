import { Suspense } from "react";
import { useLocation } from "react-router-dom";
import ErrorBoundary from "@/components/ErrorBoundary";
import ToastProvider from "@/components/toast/ToastProvider";
import AppRoutes from "@/router";

export default function App() {
  const location = useLocation();

  return (
    <ToastProvider>
      <ErrorBoundary resetKey={location.key}>
        <Suspense
          fallback={
            <div className="page-center" role="status">
              加载中...
            </div>
          }
        >
          <AppRoutes />
        </Suspense>
      </ErrorBoundary>
    </ToastProvider>
  );
}
