import { useState, type FormEvent } from "react";
import { useToast } from "@/components/toast/ToastContext";
import styles from "./SearchBar.module.css";

function SearchIcon() {
  return (
    <svg
      viewBox="0 0 24 24"
      width="18"
      height="18"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      aria-hidden="true"
    >
      <circle cx="11" cy="11" r="7" />
      <path d="m16.5 16.5 4 4" />
    </svg>
  );
}

export default function SearchBar() {
  const [keyword, setKeyword] = useState("");
  const { showToast } = useToast();

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    showToast(
      keyword.trim()
        ? "搜索功能开发中，先看看推荐吧"
        : "输入关键词再搜索",
    );
  }

  return (
    <div className={styles.wrap}>
      <form className={styles.form} role="search" onSubmit={handleSubmit}>
        <input
          className={styles.input}
          type="search"
          value={keyword}
          placeholder="登录探索更多内容"
          aria-label="搜索内容"
          onChange={(event) => setKeyword(event.target.value)}
        />
        {keyword && (
          <button
            type="button"
            className={styles.clear}
            aria-label="清空搜索"
            onClick={() => setKeyword("")}
          >
            ×
          </button>
        )}
        <button type="submit" className={styles.button} aria-label="搜索">
          <SearchIcon />
        </button>
      </form>
    </div>
  );
}
