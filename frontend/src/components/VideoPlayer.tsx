import { useEffect, useRef, useState } from "react";
import { fetchVideoPlay } from "@/api/files";
import styles from "./VideoPlayer.module.css";

export default function VideoPlayer({
  videoKey,
  poster,
  title,
}: {
  videoKey: string;
  poster?: string;
  title: string;
}) {
  const videoRef = useRef<HTMLVideoElement>(null);
  const [playUrl, setPlayUrl] = useState<string>();
  const [sources, setSources] = useState<{ quality: string; playUrl: string }[]>([]);
  const [loading, setLoading] = useState(true);
  const [muted, setMuted] = useState(false);
  const [failed, setFailed] = useState(false);
  const [reload, setReload] = useState(0);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setFailed(false);
    setPlayUrl(undefined);
    setSources([]);

    fetchVideoPlay(videoKey)
      .then((info) => {
        if (cancelled) {
          return;
        }
        if (!info.playUrl) {
          setFailed(true);
          return;
        }
        setPlayUrl(info.playUrl);
        setSources(info.sources ?? []);
      })
      .catch(() => {
        if (!cancelled) {
          setFailed(true);
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [videoKey, reload]);

  useEffect(() => {
    const video = videoRef.current;

    if (!video || !playUrl || !/\.m3u8(\?|$)/i.test(playUrl)) {
      return;
    }

    if (video.canPlayType("application/vnd.apple.mpegurl")) {
      return;
    }

    let cancelled = false;
    let destroy: (() => void) | undefined;

    void import("hls.js")
      .then(({ default: Hls }) => {
        if (cancelled || !Hls.isSupported()) {
          return;
        }

        const hls = new Hls();
        hls.loadSource(playUrl);
        hls.attachMedia(video);
        hls.on(Hls.Events.ERROR, () => setFailed(true));
        destroy = () => hls.destroy();
      })
      .catch(() => setFailed(true));

    return () => {
      cancelled = true;
      destroy?.();
    };
  }, [playUrl]);

  const tryAutoplay = () => {
    const video = videoRef.current;

    if (!video) {
      return;
    }

    try {
      const result = video.play();

      if (result && typeof result.catch === "function") {
        result.catch(() => {
          if (video.muted) {
            return;
          }

          // 浏览器拦截带声音自动播放时，自动静音继续播放
          video.muted = true;
          setMuted(true);

          try {
            void video.play()?.catch?.(() => undefined);
          } catch {
            // ignore
          }
        });
      }
    } catch {
      // ignore
    }
  };

  const unmute = () => {
    const video = videoRef.current;

    if (!video) {
      return;
    }

    video.muted = false;
    setMuted(false);

    try {
      void video.play()?.catch?.(() => undefined);
    } catch {
      // ignore
    }
  };

  if (failed) {
    return (
      <div className={styles.error} role="alert">
        视频加载失败，请稍后重试
        <button type="button" onClick={() => setReload((value) => value + 1)}>
          重试
        </button>
      </div>
    );
  }

  if (loading || !playUrl) {
    return <div className={styles.loading}>视频加载中...</div>;
  }

  const isHls = /\.m3u8(\?|$)/i.test(playUrl);

  return (
    <div className={styles.wrap}>
      <video
        ref={videoRef}
        data-testid="detail-video"
        className={styles.video}
        src={isHls ? undefined : playUrl}
        poster={poster}
        controls
        autoPlay
        muted={muted}
        playsInline
        preload="auto"
        aria-label={title}
        onCanPlay={tryAutoplay}
        onVolumeChange={() => setMuted(Boolean(videoRef.current?.muted))}
        onError={() => setFailed(true)}
      />
      {muted && (
        <button type="button" className={styles.unmute} onClick={unmute}>
          开启声音
        </button>
      )}
      {sources.length > 1 && (
        <div className={styles.qualities} role="group" aria-label="清晰度">
          {sources.map((source) => (
            <button
              key={source.quality}
              type="button"
              className={
                source.playUrl === playUrl
                  ? `${styles.quality} ${styles.qualityActive}`
                  : styles.quality
              }
              onClick={() => setPlayUrl(source.playUrl)}
            >
              {source.quality}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
