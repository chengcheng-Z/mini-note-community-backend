import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, test, vi } from "vitest";
import { usePullToRefresh } from "./usePullToRefresh";

function Probe({
  onRefresh,
}: {
  onRefresh: () => Promise<void> | void;
}) {
  const { bind, distance, refreshing, ready } = usePullToRefresh(onRefresh);

  return (
    <div data-testid="area" {...bind}>
      <span data-testid="distance">{distance}</span>
      <span data-testid="state">
        {refreshing ? "refreshing" : ready ? "ready" : distance > 0 ? "pulling" : "idle"}
      </span>
    </div>
  );
}

describe("usePullToRefresh", () => {
  afterEach(() => {
    Object.defineProperty(window, "scrollY", {
      value: 0,
      configurable: true,
    });
  });

  test("refreshes after pulling past the threshold", async () => {
    const onRefresh = vi.fn().mockResolvedValue(undefined);
    render(<Probe onRefresh={onRefresh} />);
    const area = screen.getByTestId("area");

    fireEvent.touchStart(area, { touches: [{ clientY: 0 }] });
    fireEvent.touchMove(area, { touches: [{ clientY: 160 }] });

    expect(screen.getByTestId("state")).toHaveTextContent("ready");

    fireEvent.touchEnd(area);

    await waitFor(() => expect(onRefresh).toHaveBeenCalledTimes(1));
    await waitFor(() =>
      expect(screen.getByTestId("state")).toHaveTextContent("idle"),
    );
  });

  test("ignores short pulls", () => {
    const onRefresh = vi.fn();
    render(<Probe onRefresh={onRefresh} />);
    const area = screen.getByTestId("area");

    fireEvent.touchStart(area, { touches: [{ clientY: 0 }] });
    fireEvent.touchMove(area, { touches: [{ clientY: 40 }] });
    fireEvent.touchEnd(area);

    expect(screen.getByTestId("state")).toHaveTextContent("idle");
    expect(onRefresh).not.toHaveBeenCalled();
  });

  test("ignores pulls when the page is scrolled", () => {
    Object.defineProperty(window, "scrollY", {
      value: 200,
      configurable: true,
    });
    const onRefresh = vi.fn();
    render(<Probe onRefresh={onRefresh} />);
    const area = screen.getByTestId("area");

    fireEvent.touchStart(area, { touches: [{ clientY: 0 }] });
    fireEvent.touchMove(area, { touches: [{ clientY: 200 }] });
    fireEvent.touchEnd(area);

    expect(onRefresh).not.toHaveBeenCalled();
  });
});
