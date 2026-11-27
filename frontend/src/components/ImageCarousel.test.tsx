import { fireEvent, render, screen, within } from "@testing-library/react";
import { describe, expect, test } from "vitest";
import ImageCarousel from "./ImageCarousel";

const images = ["a.png", "b.png", "c.png"];

function renderCarousel() {
  return render(<ImageCarousel images={images} title="测试笔记" />);
}

describe("ImageCarousel", () => {
  test("opens a lightbox and switches images", () => {
    renderCarousel();

    fireEvent.click(screen.getByRole("button", { name: "查看大图" }));

    const dialog = screen.getByRole("dialog", { name: "图片预览" });
    expect(
      within(dialog).getByRole("img", { name: "测试笔记 第 1 张" }),
    ).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "关闭预览" })).toHaveFocus();

    fireEvent.click(within(dialog).getByRole("button", { name: "下一张" }));

    expect(
      within(dialog).getByRole("img", { name: "测试笔记 第 2 张" }),
    ).toBeInTheDocument();
    expect(within(dialog).getByTestId("lightbox-counter")).toHaveTextContent(
      "2 / 3",
    );
  });

  test("supports arrow keys and Escape", () => {
    renderCarousel();
    fireEvent.click(screen.getByRole("button", { name: "查看大图" }));

    fireEvent.keyDown(document, { key: "ArrowRight" });
    expect(screen.getByTestId("lightbox-counter")).toHaveTextContent("2 / 3");

    fireEvent.keyDown(document, { key: "ArrowLeft" });
    expect(screen.getByTestId("lightbox-counter")).toHaveTextContent("1 / 3");

    fireEvent.keyDown(document, { key: "Escape" });
    expect(
      screen.queryByRole("dialog", { name: "图片预览" }),
    ).not.toBeInTheDocument();
  });

  test("closes when clicking the backdrop", () => {
    renderCarousel();
    fireEvent.click(screen.getByRole("button", { name: "查看大图" }));

    fireEvent.click(screen.getByTestId("lightbox-overlay"));

    expect(
      screen.queryByRole("dialog", { name: "图片预览" }),
    ).not.toBeInTheDocument();
  });
});
