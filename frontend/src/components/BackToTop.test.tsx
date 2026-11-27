import { fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, test, vi } from "vitest";
import BackToTop from "./BackToTop";

describe("BackToTop", () => {
  afterEach(() => {
    Object.defineProperty(window, "scrollY", {
      value: 0,
      configurable: true,
    });
    vi.restoreAllMocks();
  });

  test("appears after scrolling and scrolls back to top", () => {
    const scrollSpy = vi.spyOn(window, "scrollTo").mockImplementation(() => undefined);
    render(<BackToTop />);

    expect(
      screen.queryByRole("button", { name: "回到顶部" }),
    ).not.toBeInTheDocument();

    Object.defineProperty(window, "scrollY", {
      value: 900,
      configurable: true,
    });
    fireEvent.scroll(window);

    fireEvent.click(screen.getByRole("button", { name: "回到顶部" }));

    expect(scrollSpy).toHaveBeenCalledWith({
      top: 0,
      behavior: "smooth",
    });
  });

  test("hides again after returning to the top", () => {
    render(<BackToTop />);

    Object.defineProperty(window, "scrollY", {
      value: 900,
      configurable: true,
    });
    fireEvent.scroll(window);
    expect(
      screen.getByRole("button", { name: "回到顶部" }),
    ).toBeInTheDocument();

    Object.defineProperty(window, "scrollY", {
      value: 0,
      configurable: true,
    });
    fireEvent.scroll(window);

    expect(
      screen.queryByRole("button", { name: "回到顶部" }),
    ).not.toBeInTheDocument();
  });
});
