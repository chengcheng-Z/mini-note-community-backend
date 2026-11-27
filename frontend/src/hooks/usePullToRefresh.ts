import { useRef, useState, type TouchEvent } from "react";

const THRESHOLD = 70;
const MAX_DISTANCE = 100;

export function usePullToRefresh(
  onRefresh: () => Promise<unknown> | unknown,
) {
  const [distance, setDistance] = useState(0);
  const [refreshing, setRefreshing] = useState(false);
  const startYRef = useRef<number | null>(null);
  const distanceRef = useRef(0);
  const refreshingRef = useRef(false);

  function updateDistance(next: number) {
    distanceRef.current = next;
    setDistance(next);
  }

  function handleTouchStart(event: TouchEvent<HTMLDivElement>) {
    if (refreshingRef.current || window.scrollY > 0) {
      return;
    }

    startYRef.current = event.touches[0]?.clientY ?? null;
  }

  function handleTouchMove(event: TouchEvent<HTMLDivElement>) {
    if (startYRef.current === null || refreshingRef.current) {
      return;
    }

    const currentY = event.touches[0]?.clientY;

    if (currentY === undefined) {
      return;
    }

    const delta = currentY - startYRef.current;

    if (delta <= 0) {
      updateDistance(0);
      return;
    }

    updateDistance(Math.min(delta * 0.5, MAX_DISTANCE));
  }

  async function handleTouchEnd() {
    const shouldRefresh = distanceRef.current >= THRESHOLD;
    startYRef.current = null;
    updateDistance(0);

    if (!shouldRefresh || refreshingRef.current) {
      return;
    }

    refreshingRef.current = true;
    setRefreshing(true);

    try {
      await onRefresh();
    } finally {
      refreshingRef.current = false;
      setRefreshing(false);
    }
  }

  return {
    bind: {
      onTouchStart: handleTouchStart,
      onTouchMove: handleTouchMove,
      onTouchEnd: () => void handleTouchEnd(),
      onTouchCancel: () => {
        startYRef.current = null;
        updateDistance(0);
      },
    },
    distance,
    refreshing,
    ready: distance >= THRESHOLD,
  };
}
