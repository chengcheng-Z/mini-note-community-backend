import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";
import ToastProvider from "@/components/toast/ToastProvider";
import SearchBar from "./SearchBar";

describe("SearchBar", () => {
  test("shows a friendly hint when searching", async () => {
    render(
      <ToastProvider>
        <SearchBar />
      </ToastProvider>,
    );

    fireEvent.change(screen.getByLabelText("搜索内容"), {
      target: { value: "露营" },
    });
    fireEvent.click(screen.getByRole("button", { name: "搜索" }));

    expect(
      await screen.findByText(/搜索功能开发中/),
    ).toBeInTheDocument();
  });
});
