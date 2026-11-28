import { useEffect, useRef, useState, type CSSProperties } from "react";
import { Link } from "react-router-dom";
import { fetchVideoPlay } from "@/api/files";
import type { NoteFeedItem } from "@/api/types";
import { formatCount, formatDuration } from "@/lib/format";
import { pageLoaders } from "@/routes/pages";
import styles from "./NoteCard.module.css";

function HeartIcon() {
  return (
    <svg
      viewBox="0 0 24 24"
      width="14"
      height="14"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      aria-hidden="true"
    >
      <path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8l1.1 1L12 21l7.7-7.6 1.1-1a5.5 5.5 0 0 0 0-7.8Z" />
    </svg>
  );
}

function VideoPreview({
  src,
  videoKey,
  poster,
}: {
  src?: string;
  videoKey?: string;
  poster?: string;
}) {
  const containerRef = useRef<HTMLDivElement>(null);
  const videoRef = useRef<HTMLVideoElement>(null);
  const [playUrl, setPlayUrl] = useState<string | undefined>(src);
  const [visible, setVisible] = useState(false);
  const [hovered, setHovered] = useState(false);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    setPlayUrl(src);
    setFailed(false);
  }, [src]);

  useEffect(() => {
    const container = containerRef.current;

    if (!container || typeof IntersectionObserver === "undefined") {
      setVisible(true);
      return;
    }

    const observer = new IntersectionObserver(
      (entries) => {
        const entry = entries[0];

        if (entry) {
          setVisible(entry.isIntersecting);
        }
      },
      { threshold: 0.5 },
    );

    observer.observe(container);
    return () => observer.disconnect();
  }, []);

  useEffect(() => {
    if (!visible || playUrl || !videoKey || failed) {
      return;
    }

    let cancelled = false;

    fetchVideoPlay(videoKey)
      .then((info) => {
        if (cancelled) {
          return;
        }

        if (info.playUrl) {
          setPlayUrl(info.playUrl);
        } else {
          setFailed(true);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setFailed(true);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [visible, playUrl, videoKey, failed]);

  useEffect(() => {
    const video = videoRef.current;

    if (!video) {
      return;
    }

    const reducedMotion = window.matchMedia?.(
      "(prefers-reduced-motion: reduce)",
    ).matches;

    if (visible && hovered && !reducedMotion) {
      void video.play().catch(() => undefined);
    } else {
      try {
        video.pause();
      } catch {
        // jsdom 等环境未实现媒体播放
      }
    }
  }, [visible, hovered, playUrl]);

  return (
    <div
      ref={containerRef}
      className={styles.videoWrap}
      onMouseEnter={() => setHovered(true)}
      onMouseLeave={() => setHovered(false)}
    >
      {playUrl ? (
        <video
          ref={videoRef}
          data-testid="note-video"
          className={styles.media}
          src={playUrl}
          poster={poster}
          muted
          loop
          playsInline
          preload="auto"
        />
      ) : poster ? (
        <img
          className={styles.media}
          src={poster}
          alt=""
          loading="lazy"
          decoding="async"
        />
      ) : (
        <div className={styles.videoFallback} aria-hidden="true" />
      )}
      <span className={styles.playBadge} aria-hidden="true">
        <svg viewBox="0 0 24 24" width="14" height="14" fill="currentColor">
          <path d="M8 5.2v13.6a1 1 0 0 0 1.53.85l10.4-6.8a1 1 0 0 0 0-1.7L9.53 4.35A1 1 0 0 0 8 5.2Z" />
        </svg>
      </span>
    </div>
  );
}

export default function NoteCard({
  note,
  index = 0,
}: {
  note: NoteFeedItem;
  index?: number;
}) {
  const duration = formatDuration(note.videoDuration);
  const isVideo = note.type === 1 && Boolean(note.videoUri || note.videoKey);

  return (
    <article
      className={styles.card}
      style={{ "--i": index } as CSSProperties}
    >
      <Link
        to={`/note/${note.id}`}
        className={styles.link}
        onMouseEnter={() => void pageLoaders.noteDetail()}
        onFocus={() => void pageLoaders.noteDetail()}
      >
        <div
          className={
            isVideo ? `${styles.coverWrap} ${styles.videoCover}` : styles.coverWrap
          }
        >
          {isVideo ? (
            <VideoPreview
              src={note.videoUri ?? undefined}
              videoKey={note.videoKey ?? undefined}
              poster={note.videoCover ?? note.cover}
            />
          ) : (
            <img
              className={styles.media}
              src={note.cover}
              alt={note.title}
              loading="lazy"
              decoding="async"
            />
          )}

          {note.type === 1 && duration && (
            <span data-testid="note-duration" className={styles.duration}>
              {duration}
            </span>
          )}
        </div>

        <div className={styles.body}>
          <h2 className={styles.title}>{note.title}</h2>
          <div className={styles.meta}>
            <img
              className={styles.avatar}
              src={note.creator.avatar}
              alt=""
              loading="lazy"
            />
            <span className={styles.author}>{note.creator.nickName}</span>
            <span
              className={styles.likes}
              aria-label={`${note.likeCount} 个赞`}
            >
              <HeartIcon />
              {formatCount(note.likeCount)}
            </span>
          </div>
        </div>
      </Link>
    </article>
  );
}
