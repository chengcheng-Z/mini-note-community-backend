import { Component, type ErrorInfo, type ReactNode } from "react";
import { Link } from "react-router-dom";
import styles from "./ErrorBoundary.module.css";

type Props = {
  children: ReactNode;
  resetKey?: string;
};

type State = {
  hasError: boolean;
};

export default class ErrorBoundary extends Component<Props, State> {
  state: State = { hasError: false };

  static getDerivedStateFromError(): State {
    return { hasError: true };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    console.error("页面渲染失败", error, info.componentStack);
  }

  componentDidUpdate(previousProps: Props) {
    if (this.state.hasError && previousProps.resetKey !== this.props.resetKey) {
      this.setState({ hasError: false });
    }
  }

  render() {
    if (!this.state.hasError) {
      return this.props.children;
    }

    return (
      <div className={styles.page} role="alert">
        <h1 className={styles.title}>页面出错了</h1>
        <p className={styles.text}>可以重试，或回到首页继续浏览。</p>
        <div className={styles.actions}>
          <button
            type="button"
            className={styles.retry}
            onClick={() => this.setState({ hasError: false })}
          >
            重试
          </button>
          <Link to="/" className={styles.home}>
            返回首页
          </Link>
        </div>
      </div>
    );
  }
}
