import { useEffect, useRef } from "react";
import { createPortal } from "react-dom";
import styles from "./ImageLightbox.module.css";

function Chevron({ direction }: { direction: "left" | "right" }) {
  return (
    <svg viewBox="0 0 24 24" width="28" height="28" aria-hidden="true">
      <path
        d={direction === "left" ? "M15 5 8 12l7 7" : "M9 5l7 7-7 7"}
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export default function ImageLightbox({
  images,
  index,
  title,
  onIndexChange,
  onClose,
}: {
  images: string[];
  index: number;
  title: string;
  onIndexChange: (index: number) => void;
  onClose: () => void;
}) {
  const closeRef = useRef<HTMLButtonElement>(null);
  const previousFocusRef = useRef<Element | null>(null);

  useEffect(() => {
    previousFocusRef.current = document.activeElement;
    closeRef.current?.focus();
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    return () => {
      document.body.style.overflow = previousOverflow;

      if (previousFocusRef.current instanceof HTMLElement) {
        previousFocusRef.current.focus();
      }
    };
  }, []);

  useEffect(() => {
    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        onClose();
      } else if (event.key === "ArrowLeft") {
        onIndexChange((index - 1 + images.length) % images.length);
      } else if (event.key === "ArrowRight") {
        onIndexChange((index + 1) % images.length);
      }
    }

    document.addEventListener("keydown", handleKeyDown);
    return () => document.removeEventListener("keydown", handleKeyDown);
  }, [images.length, index, onClose, onIndexChange]);

  return createPortal(
    <div
      className={styles.overlay}
      data-testid="lightbox-overlay"
      onClick={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="图片预览"
        className={styles.dialog}
      >
        <button
          ref={closeRef}
          type="button"
          className={styles.close}
          aria-label="关闭预览"
          onClick={onClose}
        >
          <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true">
            <path
              d="M6 6l12 12M18 6 6 18"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
            />
          </svg>
        </button>

        {images.length > 1 && (
          <button
            type="button"
            className={`${styles.arrow} ${styles.left}`}
            aria-label="上一张"
            onClick={() =>
              onIndexChange((index - 1 + images.length) % images.length)
            }
          >
            <Chevron direction="left" />
          </button>
        )}

        <img
          className={styles.image}
          src={images[index]}
          alt={`${title} 第 ${index + 1} 张`}
        />

        {images.length > 1 && (
          <button
            type="button"
            className={`${styles.arrow} ${styles.right}`}
            aria-label="下一张"
            onClick={() => onIndexChange((index + 1) % images.length)}
          >
            <Chevron direction="right" />
          </button>
        )}

        <span data-testid="lightbox-counter" className={styles.counter}>
          {index + 1} / {images.length}
        </span>
      </div>
    </div>,
    document.body,
  );
}
