import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";
import MessagesPage from "./MessagesPage";

describe("MessagesPage", () => {
  test("switches between message categories", () => {
    render(<MessagesPage />);

    expect(
      screen.getByRole("heading", { name: "暂无赞和收藏" }),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole("tab", { name: "私信" }));

    expect(
      screen.getByRole("heading", { name: "暂无私信" }),
    ).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "私信" })).toHaveAttribute(
      "aria-selected",
      "true",
    );
  });
});
