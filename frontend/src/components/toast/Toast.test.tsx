import { act, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, test, vi } from "vitest";
import ToastProvider from "./ToastProvider";
import { useToast } from "./ToastContext";

function Demo() {
  const { showToast } = useToast();

  return (
    <button type="button" onClick={() => showToast("操作成功", "success")}>
      显示提示
    </button>
  );
}

describe("Toast", () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  test("shows a toast and hides it after three seconds", () => {
    render(
      <ToastProvider>
        <Demo />
      </ToastProvider>,
    );

    fireEvent.click(screen.getByRole("button", { name: "显示提示" }));

    expect(screen.getByRole("status")).toHaveTextContent("操作成功");

    act(() => {
      vi.advanceTimersByTime(3000);
    });

    expect(screen.queryByText("操作成功")).not.toBeInTheDocument();
  });

  test("keeps at most three toasts on screen", () => {
    function Many() {
      const { showToast } = useToast();

      return (
        <button
          type="button"
          onClick={() => {
            showToast("第一条");
            showToast("第二条");
            showToast("第三条");
            showToast("第四条");
          }}
        >
          连续提示
        </button>
      );
    }

    render(
      <ToastProvider>
        <Many />
      </ToastProvider>,
    );

    fireEvent.click(screen.getByRole("button", { name: "连续提示" }));

    expect(screen.getAllByRole("status")).toHaveLength(3);
    expect(screen.queryByText("第一条")).not.toBeInTheDocument();
  });

  test("throws when used outside the provider", () => {
    const spy = vi.spyOn(console, "error").mockImplementation(() => undefined);

    expect(() => render(<Demo />)).toThrow(
      "useToast 必须在 ToastProvider 内使用",
    );

    spy.mockRestore();
  });
});
