import { NavLink, useLocation } from "react-router-dom";
import styles from "./TabBar.module.css";

const tabs = [
  { to: "/", label: "首页", icon: "home" },
  { to: "/messages", label: "消息", icon: "message" },
  { to: "/publish", label: "发布", icon: "plus" },
  { to: "/profile", label: "我的", icon: "user" },
];

function Icon({ name }: { name: string }) {
  if (name === "home") {
    return (
      <svg
        viewBox="0 0 24 24"
        width="22"
        height="22"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
        aria-hidden="true"
      >
        <path d="m4 10 8-7 8 7v9a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-9Z" />
        <path d="M9 21v-7h6v7" />
      </svg>
    );
  }

  if (name === "plus") {
    return (
      <svg
        viewBox="0 0 24 24"
        width="20"
        height="20"
        fill="none"
        stroke="currentColor"
        strokeWidth="2.2"
        strokeLinecap="round"
        aria-hidden="true"
      >
        <path d="M12 5v14M5 12h14" />
      </svg>
    );
  }

  if (name === "message") {
    return (
      <svg
        viewBox="0 0 24 24"
        width="22"
        height="22"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.8"
        strokeLinecap="round"
        strokeLinejoin="round"
        aria-hidden="true"
      >
        <path d="M21 11.5a8.5 8.5 0 0 1-8.5 8.5H8l-5 3 1.4-5.2A8.5 8.5 0 1 1 21 11.5Z" />
        <path d="M8.5 11.5h7M8.5 14.5h4" />
      </svg>
    );
  }

  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <circle cx="12" cy="8" r="4" />
      <path d="M4 21a8 8 0 0 1 16 0" />
    </svg>
  );
}

export default function TabBar() {
  const location = useLocation();

  if (location.pathname.startsWith("/note/")) {
    return null;
  }

  return (
    <nav className={styles.tabbar} aria-label="主导航">
      {tabs.map((tab) => (
        <NavLink
          key={tab.to}
          to={tab.to}
          end={tab.to === "/"}
          className={({ isActive }) =>
            isActive ? `${styles.tab} ${styles.active}` : styles.tab
          }
        >
          <span
            className={
              tab.icon === "plus"
                ? `${styles.icon} ${styles.publishIcon}`
                : styles.icon
            }
          >
            <Icon name={tab.icon} />
          </span>
          <span className={styles.label}>{tab.label}</span>
        </NavLink>
      ))}
    </nav>
  );
}
