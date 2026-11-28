import { Link, useLocation, useSearchParams } from "react-router-dom";
import { useAuth } from "@/auth/useAuth";
import { pageLoaders } from "@/routes/pages";
import styles from "./SideBar.module.css";

function Icon({ name }: { name: string }) {
  const common = {
    width: 22,
    height: 22,
    viewBox: "0 0 24 24",
    fill: "none",
    stroke: "currentColor",
    strokeWidth: 1.8,
    strokeLinecap: "round" as const,
    strokeLinejoin: "round" as const,
    "aria-hidden": true,
  };

  if (name === "compass") {
    return (
      <svg {...common}>
        <circle cx="12" cy="12" r="9" />
        <path d="m15.5 8.5-2 5-5 2 2-5 5-2Z" />
      </svg>
    );
  }

  if (name === "video") {
    return (
      <svg {...common}>
        <rect x="3" y="5" width="18" height="14" rx="3" />
        <path d="m10 9 5 3-5 3V9Z" />
      </svg>
    );
  }

  if (name === "note") {
    return (
      <svg {...common}>
        <rect x="4" y="3" width="16" height="18" rx="3" />
        <path d="M8 8h8M8 12h8M8 16h5" />
      </svg>
    );
  }

  if (name === "message") {
    return (
      <svg {...common}>
        <path d="M21 11.5a8.5 8.5 0 0 1-8.5 8.5H8l-5 3 1.4-5.2A8.5 8.5 0 1 1 21 11.5Z" />
        <path d="M8.5 11.5h7M8.5 14.5h4" />
      </svg>
    );
  }

  if (name === "plus") {
    return (
      <svg {...common}>
        <path d="M12 5v14M5 12h14" />
      </svg>
    );
  }

  return (
    <svg {...common}>
      <circle cx="12" cy="8" r="4" />
      <path d="M4 21a8 8 0 0 1 16 0" />
    </svg>
  );
}

type NavItem = {
  label: string;
  to: string;
  type?: string;
  icon: string;
  badge?: string;
};

const TYPE_ITEMS: NavItem[] = [
  { label: "发现", to: "/", type: "all", icon: "compass" },
  { label: "视频", to: "/?type=video", type: "video", icon: "video" },
  { label: "笔记", to: "/?type=note", type: "note", icon: "note" },
  { label: "消息", to: "/messages", icon: "message" },
];

const ACTION_ITEMS = [
  { label: "发布", to: "/publish", icon: "plus" },
  { label: "我的", to: "/profile", icon: "user" },
];

const PRIVATE_ACTION_PATHS = new Set(["/profile"]);

export default function SideBar() {
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const { isLoggedIn } = useAuth();
  const currentType = searchParams.get("type") ?? "all";
  const actionItems = isLoggedIn
    ? ACTION_ITEMS
    : ACTION_ITEMS.filter((item) => !PRIVATE_ACTION_PATHS.has(item.to));

  return (
    <aside className={styles.sidebar} aria-label="侧边导航">
      <Link to="/" className={styles.brand}>
        小红薯
      </Link>

      <nav className={styles.group}>
        {TYPE_ITEMS.map((item) => {
          const active =
            item.to === "/messages"
              ? location.pathname === "/messages"
              : location.pathname === "/" && currentType === item.type;
          const prefetch =
            item.to === "/messages" ? pageLoaders.messages : pageLoaders.home;

          return (
            <Link
              key={item.label}
              to={item.to}
              className={active ? `${styles.item} ${styles.active}` : styles.item}
              aria-current={active ? "page" : undefined}
              onMouseEnter={() => void prefetch()}
              onFocus={() => void prefetch()}
            >
              <Icon name={item.icon} />
              <span>{item.label}</span>
              {item.badge && <span className={styles.badge}>{item.badge}</span>}
            </Link>
          );
        })}

        {!isLoggedIn && (
          <Link to="/login" className={styles.loginButton}>
            登录
          </Link>
        )}
      </nav>

      <div className={styles.spacer} />
      <div className={styles.divider} />

      <nav className={styles.group}>
        {actionItems.map((item) => {
          const active = location.pathname === item.to;
          const prefetch =
            item.to === "/publish"
              ? pageLoaders.publish
              : pageLoaders.profile;

          return (
            <Link
              key={item.label}
              to={item.to}
              className={active ? `${styles.item} ${styles.active}` : styles.item}
              aria-current={active ? "page" : undefined}
              onMouseEnter={() => void prefetch()}
              onFocus={() => void prefetch()}
            >
              <Icon name={item.icon} />
              <span>{item.label}</span>
            </Link>
          );
        })}
      </nav>
    </aside>
  );
}
