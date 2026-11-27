import { useState } from "react";
import { EmptyState } from "@/components/states";
import styles from "./MessagesPage.module.css";

const MESSAGE_TABS = [
  {
    value: "likes",
    label: "赞和收藏",
    description: "收到的赞和收藏会显示在这里。",
  },
  {
    value: "follows",
    label: "新增关注",
    description: "新的关注会显示在这里。",
  },
  {
    value: "comments",
    label: "评论和@",
    description: "评论和@提醒会显示在这里。",
  },
  {
    value: "chats",
    label: "私信",
    description: "和好友的私信会显示在这里。",
  },
] as const;

type MessageTab = (typeof MESSAGE_TABS)[number];

export default function MessagesPage() {
  const [activeTab, setActiveTab] = useState<MessageTab>(MESSAGE_TABS[0]);

  return (
    <div className={styles.page}>
      <header className={styles.header}>
        <h1 className={styles.title}>消息</h1>
        <p className={styles.subtitle}>互动和私信都会出现在这里</p>
      </header>

      <div className={styles.tabs} role="tablist" aria-label="消息分类">
        {MESSAGE_TABS.map((tab) => {
          const active = activeTab.value === tab.value;

          return (
            <button
              key={tab.value}
              type="button"
              role="tab"
              id={`message-tab-${tab.value}`}
              aria-selected={active}
              aria-controls="message-panel"
              className={active ? `${styles.tab} ${styles.active}` : styles.tab}
              onClick={() => setActiveTab(tab)}
            >
              {tab.label}
            </button>
          );
        })}
      </div>

      <section
        id="message-panel"
        className={styles.panel}
        role="tabpanel"
        aria-labelledby={`message-tab-${activeTab.value}`}
      >
        <EmptyState
          title={`暂无${activeTab.label}`}
          description={activeTab.description}
        />
      </section>
    </div>
  );
}
