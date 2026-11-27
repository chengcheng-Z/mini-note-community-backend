import { createContext, useContext } from "react";

export type ToastType = "info" | "success" | "error";

export type ToastApi = {
  showToast: (message: string, type?: ToastType) => void;
};

export const ToastContext = createContext<ToastApi | null>(null);

export function useToast(): ToastApi {
  const context = useContext(ToastContext);

  if (!context) {
    throw new Error("useToast 必须在 ToastProvider 内使用");
  }

  return context;
}
