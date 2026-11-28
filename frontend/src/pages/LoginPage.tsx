import { useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import {
  loginWithCode,
  loginWithPassword,
  registerWithPassword,
  sendVerificationCode,
} from "@/api/auth";
import { ApiError } from "@/api/client";
import { useAuth } from "@/auth/useAuth";
import { isMockEnabled } from "@/mocks/config";
import { safeRedirect } from "@/lib/redirect";
import styles from "./LoginPage.module.css";

const PHONE_PATTERN = /^1[3-9]\d{9}$/;
const CODE_PATTERN = /^\d{6}$/;
const COUNTDOWN_SECONDS = 180;

type LoginMode = "code" | "password" | "register";

export default function LoginPage() {
  const [mode, setMode] = useState<LoginMode>("code");
  const [phone, setPhone] = useState("");
  const [code, setCode] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [countdown, setCountdown] = useState(0);
  const [sending, setSending] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  useEffect(() => {
    if (countdown <= 0) {
      return;
    }

    const timer = window.setTimeout(() => {
      setCountdown((value) => value - 1);
    }, 1000);

    return () => window.clearTimeout(timer);
  }, [countdown]);

  function switchMode(nextMode: LoginMode) {
    setMode(nextMode);
    setError("");
    setNotice("");
  }

  async function handleSendCode() {
    setError("");
    setNotice("");

    if (!PHONE_PATTERN.test(phone)) {
      setError("请输入正确的手机号");
      return;
    }

    setSending(true);

    try {
      await sendVerificationCode(phone);
      setCountdown(COUNTDOWN_SECONDS);
      setNotice("验证码已发送，请注意查收");
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "发送失败，请稍后重试");
    } finally {
      setSending(false);
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setNotice("");

    if (!PHONE_PATTERN.test(phone)) {
      setError("请输入正确的手机号");
      return;
    }

    if (mode === "code" && !CODE_PATTERN.test(code)) {
      setError("请输入 6 位验证码");
      return;
    }

    if (mode !== "code" && password.length < 6) {
      setError("密码长度至少 6 位");
      return;
    }

    if (mode === "register" && password !== confirmPassword) {
      setError("两次输入的密码不一致");
      return;
    }

    setSubmitting(true);

    try {
      if (mode === "code") {
        const token = await loginWithCode(phone, code);
        login(token);
      } else if (mode === "password") {
        const token = await loginWithPassword(phone, password);
        login(token);
      } else {
        await registerWithPassword(phone, password);
        const token = await loginWithPassword(phone, password);
        login(token);
      }

      navigate(safeRedirect(searchParams.get("redirect")), { replace: true });
    } catch (err) {
      setError(
        err instanceof ApiError
          ? err.message
          : mode === "register"
            ? "注册失败，请稍后重试"
            : "登录失败，请稍后重试",
      );
    } finally {
      setSubmitting(false);
    }
  }

  const isRegister = mode === "register";

  return (
    <main className={styles.page}>
      <section className={styles.brandPanel}>
        <div className={styles.brand}>
          <span className={styles.logo} aria-hidden="true" />
          小红薯
        </div>
        <h2 className={styles.slogan}>发现美好生活</h2>
        <p className={styles.brandText}>
          记录灵感、分享日常，在这里遇见同好。
        </p>
        <ul className={styles.features}>
          <li>图文与视频，随手记录生活</li>
          <li>关注喜欢的作者，看到更多灵感</li>
          <li>点赞、收藏、分享你的喜欢</li>
        </ul>
        <span className={styles.brandFoot}>小红薯 · 内容社区</span>
      </section>

      <section className={styles.card}>
        <span className={styles.eyebrow}>
          {isRegister ? "JOIN US" : "WELCOME BACK"}
        </span>
        <h1 className={styles.title}>{isRegister ? "注册" : "登录"}</h1>
        <p className={styles.subtitle}>
          账号仅支持手机号，可使用密码或验证码登录
        </p>
        {isMockEnabled() && (
          <p className={styles.hint}>演示模式：验证码固定为 123456</p>
        )}

        {!isRegister && (
          <div className={styles.tabs} role="tablist" aria-label="登录方式">
            <button
              type="button"
              role="tab"
              aria-selected={mode === "code"}
              className={
                mode === "code"
                  ? `${styles.tab} ${styles.tabActive}`
                  : styles.tab
              }
              onClick={() => switchMode("code")}
            >
              验证码登录
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={mode === "password"}
              className={
                mode === "password"
                  ? `${styles.tab} ${styles.tabActive}`
                  : styles.tab
              }
              onClick={() => switchMode("password")}
            >
              密码登录
            </button>
          </div>
        )}

        <form className={styles.form} onSubmit={handleSubmit} noValidate>
          <label className={styles.field}>
            <span className={styles.label}>手机号</span>
            <input
              className={styles.input}
              inputMode="numeric"
              autoComplete="tel"
              maxLength={11}
              value={phone}
              onChange={(event) =>
                setPhone(event.target.value.replace(/\D/g, ""))
              }
            />
          </label>

          {mode === "code" && (
            <label className={styles.field}>
              <span className={styles.label}>验证码</span>
              <div className={styles.codeRow}>
                <input
                  className={styles.input}
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  maxLength={6}
                  value={code}
                  onChange={(event) =>
                    setCode(event.target.value.replace(/\D/g, ""))
                  }
                />
                <button
                  type="button"
                  className={styles.sendButton}
                  onClick={handleSendCode}
                  disabled={sending || countdown > 0}
                >
                  {countdown > 0
                    ? `${countdown}s`
                    : sending
                      ? "发送中"
                      : "获取验证码"}
                </button>
              </div>
            </label>
          )}

          {mode !== "code" && (
            <label className={styles.field}>
              <span className={styles.label}>密码</span>
              <input
                className={styles.input}
                type="password"
                autoComplete={isRegister ? "new-password" : "current-password"}
                maxLength={20}
                value={password}
                onChange={(event) => setPassword(event.target.value)}
              />
            </label>
          )}

          {isRegister && (
            <label className={styles.field}>
              <span className={styles.label}>确认密码</span>
              <input
                className={styles.input}
                type="password"
                autoComplete="new-password"
                maxLength={20}
                value={confirmPassword}
                onChange={(event) => setConfirmPassword(event.target.value)}
              />
            </label>
          )}

          {error && (
            <p className={styles.error} role="alert">
              {error}
            </p>
          )}
          {notice && <p className={styles.notice}>{notice}</p>}

          <button type="submit" className={styles.submit} disabled={submitting}>
            {submitting
              ? isRegister
                ? "注册中..."
                : "登录中..."
              : isRegister
                ? "注册并登录"
                : "登录"}
          </button>
        </form>

        <div className={styles.switchRow}>
          {isRegister ? (
            <button
              type="button"
              className={styles.switchButton}
              onClick={() => switchMode("password")}
            >
              已有账号，去登录
            </button>
          ) : (
            <button
              type="button"
              className={styles.switchButton}
              onClick={() => switchMode("register")}
            >
              没有账号？手机号注册
            </button>
          )}
        </div>

        <Link to="/" className={styles.back}>
          先随便逛逛
        </Link>
        <p className={styles.tip}>登录即表示同意平台规则与隐私政策</p>
      </section>
    </main>
  );
}
