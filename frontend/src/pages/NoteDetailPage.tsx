import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { useNavigate, useParams } from "react-router-dom";
import { ApiError } from "@/api/client";
import { fetchLikedUsers, fetchNoteDetail } from "@/api/notes";
import { fetchFollowStatus } from "@/api/relations";
import FollowButton from "@/components/FollowButton";
import ImageCarousel from "@/components/ImageCarousel";
import LikeButton from "@/components/LikeButton";
import VideoPlayer from "@/components/VideoPlayer";
import { ErrorState } from "@/components/states";
import { useToast } from "@/components/toast/ToastContext";
import { useFollow } from "@/hooks/useFollow";
import { useLike } from "@/hooks/useLike";
import { useAuth } from "@/auth/useAuth";
import styles from "./NoteDetailPage.module.css";

function formatDate(value?: string): string {
  if (!value) {
    return "";
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return date.toLocaleDateString("zh-CN");
}

function BookmarkIcon() {
  return (
    <svg
      viewBox="0 0 24 24"
      width="20"
      height="20"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M6 4h12v16l-6-4-6 4V4Z" />
    </svg>
  );
}

function CommentIcon() {
  return (
    <svg
      viewBox="0 0 24 24"
      width="20"
      height="20"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d="M21 12a8 8 0 0 1-8 8H7l-4 3v-5.5A8 8 0 1 1 21 12Z" />
    </svg>
  );
}

function ShareIcon() {
  return (
    <svg
      viewBox="0 0 24 24"
      width="20"
      height="20"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <circle cx="18" cy="5" r="2.5" />
      <circle cx="6" cy="12" r="2.5" />
      <circle cx="18" cy="19" r="2.5" />
      <path d="m8.2 10.8 7.6-4.3M8.2 13.2l7.6 4.3" />
    </svg>
  );
}

export default function NoteDetailPage() {
  const { id } = useParams<{ id: string }>();
  const noteId = Number(id);
  const [showAllLiked, setShowAllLiked] = useState(false);
  const navigate = useNavigate();
  const { showToast } = useToast();
  const { isLoggedIn } = useAuth();

  const query = useQuery({
    queryKey: ["note", noteId],
    queryFn: () => fetchNoteDetail(noteId),
    enabled: Number.isInteger(noteId) && noteId > 0,
  });

  const note = query.data;
  const likedUsers = useQuery({
    queryKey: ["note-liked-users", noteId],
    queryFn: () => fetchLikedUsers(noteId),
    enabled: Number.isInteger(noteId) && noteId > 0,
  });
  const followStatusQuery = useQuery({
    queryKey: ["relation", note?.creatorId],
    queryFn: () => fetchFollowStatus(note!.creatorId),
    enabled: Boolean(
      note && isLoggedIn && typeof note.following !== "boolean",
    ),
  });
  const following =
    typeof note?.following === "boolean"
      ? note.following
      : (followStatusQuery.data?.following ?? false);
  const like = useLike(noteId, note?.liked ?? false);
  const follow = useFollow(note?.creatorId ?? 0, noteId, following);

  useEffect(() => {
    if (like.error) {
      showToast(like.error, "error");
    }
  }, [like.error, showToast]);

  useEffect(() => {
    if (follow.error) {
      showToast(follow.error, "error");
    }
  }, [follow.error, showToast]);

  async function handleShare() {
    try {
      await navigator.clipboard.writeText(window.location.href);
      showToast("链接已复制", "success");
    } catch {
      showToast("复制失败，请手动复制", "error");
    }
  }

  function handleBack() {
    if (window.history.state?.idx > 0) {
      navigate(-1);
      return;
    }

    navigate("/");
  }

  function handlePlaceholder(name: string) {
    showToast(`${name}功能开发中`);
  }

  const errorMessage =
    query.error instanceof ApiError ? query.error.message : "笔记加载失败";

  return (
    <div className={styles.page}>
      <div className={styles.topbar}>
        <button
          type="button"
          className={styles.iconButton}
          aria-label="返回"
          onClick={handleBack}
        >
          <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true">
            <path
              d="M15 5 8 12l7 7"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
        </button>
        <span className={styles.topbarTitle}>笔记</span>
        <button
          type="button"
          className={styles.textButton}
          onClick={handleShare}
        >
          分享
        </button>
      </div>

      {query.isPending && <div className={styles.loading}>加载中...</div>}

      {query.isError && (
        <ErrorState
          message={errorMessage}
          onRetry={() => void query.refetch()}
        />
      )}

      {note && (
        <article className={styles.layout}>
          <div className={styles.media}>
            {note.type === 1 ? (
              note.videoKey &&
              (note.videoStatus === undefined || note.videoStatus === 3) ? (
                <VideoPlayer
                  videoKey={note.videoKey}
                  poster={note.videoCover}
                  title={note.title}
                />
              ) : (
                <div className={styles.videoPending} data-testid="detail-video-pending">
                  视频正在转码，请稍后刷新
                </div>
              )
            ) : (
              <ImageCarousel images={note.imgUris} title={note.title} />
            )}
          </div>

          <div className={styles.panel}>
            <div className={styles.authorRow}>
              <div className={styles.author}>
                <img
                  className={styles.avatar}
                  src={note.avatar}
                  alt=""
                  loading="lazy"
                />
                <div className={styles.authorInfo}>
                  <span className={styles.authorName}>{note.creatorName}</span>
                  <span className={styles.authorHint}>分享生活灵感</span>
                </div>
              </div>
              <FollowButton
                following={following}
                pending={follow.isPending}
                onToggle={follow.toggle}
              />
            </div>

            <div className={styles.contentBlock}>
              <h1 className={styles.title}>{note.title}</h1>
              <p className={styles.content}>{note.content}</p>
              {note.topicName && (
                <span className={styles.topic}>#{note.topicName}</span>
              )}
            </div>

            <p className={styles.meta}>发布于 {formatDate(note.updateTime)}</p>

            <div className={styles.actions}>
              <div className={styles.likeSlot}>
                <LikeButton
                  liked={note.liked}
                  count={note.likeCount}
                  pending={like.isPending}
                  onToggle={like.toggle}
                />
              </div>
              <button
                type="button"
                className={styles.actionButton}
                aria-label="收藏"
                onClick={() => handlePlaceholder("收藏")}
              >
                <BookmarkIcon />
                <span>收藏</span>
              </button>
              <button
                type="button"
                className={styles.actionButton}
                aria-label="评论"
                onClick={() => handlePlaceholder("评论")}
              >
                <CommentIcon />
                <span>评论</span>
              </button>
              <button
                type="button"
                className={styles.actionButton}
                aria-label="分享笔记"
                onClick={handleShare}
              >
                <ShareIcon />
                <span>分享</span>
              </button>
            </div>

            {likedUsers.data && likedUsers.data.length > 0 && (
              <section className={styles.likedUsers}>
                <div className={styles.likedHead}>
                  <h2 className={styles.likedTitle}>点赞的人</h2>
                  <span className={styles.likedCount}>
                    {likedUsers.data.length}
                  </span>
                </div>
                <div className={styles.likedRow}>
                  {likedUsers.data.slice(0, 8).map((user) => (
                    <div key={user.userId} className={styles.likedUser}>
                      <img
                        className={styles.likedAvatar}
                        src={user.avatar || "/favicon.svg"}
                        alt=""
                        loading="lazy"
                      />
                      <span className={styles.likedName}>{user.nickname}</span>
                    </div>
                  ))}
                </div>
                {likedUsers.data.length > 8 && (
                  <button
                    type="button"
                    className={styles.likedMore}
                    onClick={() => setShowAllLiked((value) => !value)}
                  >
                    {showAllLiked
                      ? "收起"
                      : `查看全部 ${likedUsers.data.length} 人`}
                  </button>
                )}
                {showAllLiked && (
                  <div className={styles.likedAll}>
                    {likedUsers.data.map((user) => (
                      <div key={user.userId} className={styles.likedUser}>
                        <img
                          className={styles.likedAvatar}
                          src={user.avatar || "/favicon.svg"}
                          alt=""
                          loading="lazy"
                        />
                        <span className={styles.likedName}>{user.nickname}</span>
                      </div>
                    ))}
                  </div>
                )}
              </section>
            )}
          </div>
        </article>
      )}
    </div>
  );
}
