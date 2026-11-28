import { useState, type FormEvent } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ApiError } from "@/api/client";
import { fetchMe, updateUserInfo } from "@/api/users";
import type { UserInfo } from "@/api/types";
import NoteFeed from "@/components/NoteFeed";
import { EmptyState, ErrorState } from "@/components/states";
import { useRelationList } from "@/hooks/useRelationList";
import { useProfileStats } from "@/hooks/useProfileStats";
import { useAuth } from "@/auth/useAuth";
import styles from "./ProfilePage.module.css";

type ProfileTab = "notes" | "following" | "fans";

const TABS: Array<{ key: ProfileTab; label: string }> = [
  { key: "notes", label: "笔记" },
  { key: "following", label: "关注" },
  { key: "fans", label: "粉丝" },
];

function UserList({
  kind,
  userId,
}: {
  kind: "following" | "fans";
  userId: number;
}) {
  const list = useRelationList(kind, userId);
  const users = list.data?.pages.flatMap((page) => page.data) ?? [];

  if (list.isPending) {
    return <p className={styles.loading}>加载中...</p>;
  }

  if (list.isError) {
    const message =
      list.error instanceof ApiError ? list.error.message : "加载失败";
    return <ErrorState message={message} onRetry={() => void list.refetch()} />;
  }

  if (users.length === 0) {
    return (
      <EmptyState
        title={kind === "following" ? "还没有关注的人" : "还没有粉丝"}
        description={
          kind === "following"
            ? "去首页看看，遇到喜欢的作者就关注吧。"
            : "发布优质内容，会有人来关注你的。"
        }
      />
    );
  }

  return (
    <div className={styles.userList}>
      {users.map((user) => (
        <div key={user.userId} className={styles.userRow}>
          <img
            className={styles.userAvatar}
            src={user.avatar}
            alt=""
            loading="lazy"
          />
          <div className={styles.userInfo}>
            <span className={styles.userName}>{user.nickname}</span>
            {user.introduction && (
              <span className={styles.userIntro}>{user.introduction}</span>
            )}
          </div>
          {kind === "fans" && user.fansTotal !== undefined && (
            <span className={styles.userMeta}>{user.fansTotal} 粉丝</span>
          )}
        </div>
      ))}

      {list.hasNextPage && (
        <button
          type="button"
          className={styles.loadMore}
          disabled={list.isFetchingNextPage}
          onClick={() => void list.fetchNextPage()}
        >
          {list.isFetchingNextPage ? "加载中..." : "加载更多"}
        </button>
      )}
    </div>
  );
}

function EditProfileDialog({
  user,
  onClose,
}: {
  user: UserInfo;
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const [nickname, setNickname] = useState(user.nickName);
  const [introduction, setIntroduction] = useState(user.introduction ?? "");
  const [avatarFile, setAvatarFile] = useState<File>();
  const [avatarPreview, setAvatarPreview] = useState(user.avatar);
  const [error, setError] = useState("");

  const mutation = useMutation({
    mutationFn: (formData: FormData) => updateUserInfo(formData),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ["me"] });
      onClose();
    },
    onError: (err) => {
      setError(err instanceof ApiError ? err.message : "保存失败，请稍后重试");
    },
  });

  function handleAvatarChange(event: React.ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];

    if (!file) {
      return;
    }

    setAvatarFile(file);
    setAvatarPreview(URL.createObjectURL(file));
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");

    if (nickname.trim().length < 2) {
      setError("昵称至少 2 个字符");
      return;
    }

    const formData = new FormData();
    formData.append("nickname", nickname.trim());

    if (introduction.trim()) {
      formData.append("introduction", introduction.trim());
    }

    if (avatarFile) {
      formData.append("avatar", avatarFile);
    }

    mutation.mutate(formData);
  }

  return (
    <div
      className={styles.modalOverlay}
      role="presentation"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <form className={styles.modal} onSubmit={handleSubmit}>
        <h2 className={styles.modalTitle}>编辑资料</h2>

        <label className={styles.avatarPicker}>
          <img className={styles.avatarPreview} src={avatarPreview} alt="" />
          <span>更换头像</span>
          <input
            type="file"
            accept="image/*"
            className={styles.fileInput}
            onChange={handleAvatarChange}
          />
        </label>

        <label className={styles.editField}>
          <span className={styles.editLabel}>昵称</span>
          <input
            className={styles.editInput}
            value={nickname}
            maxLength={24}
            onChange={(event) => setNickname(event.target.value)}
          />
        </label>

        <label className={styles.editField}>
          <span className={styles.editLabel}>个人简介</span>
          <textarea
            className={styles.editTextarea}
            value={introduction}
            maxLength={100}
            rows={3}
            onChange={(event) => setIntroduction(event.target.value)}
          />
        </label>

        {error && (
          <p className={styles.editError} role="alert">
            {error}
          </p>
        )}

        <div className={styles.modalActions}>
          <button
            type="button"
            className={styles.secondaryButton}
            onClick={onClose}
          >
            取消
          </button>
          <button
            type="submit"
            className={styles.primaryButton}
            disabled={mutation.isPending}
          >
            {mutation.isPending ? "保存中..." : "保存"}
          </button>
        </div>
      </form>
    </div>
  );
}

export default function ProfilePage() {
  const [tab, setTab] = useState<ProfileTab>("notes");
  const [editing, setEditing] = useState(false);
  const { logout } = useAuth();
  const meQuery = useQuery({
    queryKey: ["me"],
    queryFn: fetchMe,
  });
  const stats = useProfileStats(meQuery.data?.id ?? 0);
  const noteTotal = stats.data?.notes ?? "—";
  const followingTotal = stats.data?.following ?? "—";
  const fansTotal = stats.data?.fans ?? "—";

  return (
    <div className={styles.page}>
      <h1 className="sr-only">我的</h1>

      {meQuery.isPending && <div className={styles.headerSkeleton} />}

      {meQuery.isError && (
        <ErrorState
          message={
            meQuery.error instanceof ApiError
              ? meQuery.error.message
              : "用户信息加载失败"
          }
          onRetry={() => void meQuery.refetch()}
        />
      )}

      {meQuery.data && (
        <header className={styles.header}>
          <div className={styles.banner} aria-hidden="true" />

          <div className={styles.headerBody}>
            <img
              className={styles.avatar}
              src={meQuery.data.avatar}
              alt=""
              loading="lazy"
            />
            <div className={styles.info}>
              <h2 className={styles.nickname}>{meQuery.data.nickName}</h2>
              {meQuery.data.introduction && (
                <p className={styles.introduction}>
                  {meQuery.data.introduction}
                </p>
              )}
            </div>
            <div className={styles.headerActions}>
              <button
                type="button"
                className={styles.edit}
                onClick={() => setEditing(true)}
              >
                编辑资料
              </button>
              <button
                type="button"
                className={styles.logout}
                onClick={() => void logout()}
              >
                退出登录
              </button>
            </div>
          </div>

          <div
            className={styles.stats}
            data-testid="profile-stats"
            aria-label={`${noteTotal} 个笔记，${followingTotal} 个关注，${fansTotal} 个粉丝`}
          >
            <span>
              <strong>{noteTotal}</strong>笔记
            </span>
            <span>
              <strong>{followingTotal}</strong>关注
            </span>
            <span>
              <strong>{fansTotal}</strong>粉丝
            </span>
          </div>
        </header>
      )}

      {editing && meQuery.data && (
        <EditProfileDialog
          user={meQuery.data}
          onClose={() => setEditing(false)}
        />
      )}

      <div className={styles.tabs} role="tablist" aria-label="个人主页分类">
        {TABS.map((item) => (
          <button
            key={item.key}
            type="button"
            role="tab"
            aria-selected={tab === item.key}
            className={
              tab === item.key ? `${styles.tab} ${styles.active}` : styles.tab
            }
            onClick={() => setTab(item.key)}
          >
            {item.label}
          </button>
        ))}
      </div>

      {tab === "notes" && (
        <NoteFeed
          tab="mine"
          emptyTitle="还没有发布过笔记"
          emptyDescription="点击底部发布，分享你的第一篇笔记。"
        />
      )}

      {tab === "following" && meQuery.data && (
        <UserList kind="following" userId={meQuery.data.id} />
      )}

      {tab === "fans" && meQuery.data && (
        <UserList kind="fans" userId={meQuery.data.id} />
      )}
    </div>
  );
}
