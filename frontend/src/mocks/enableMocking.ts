import { isMockEnabled } from "./config";

export async function enableMocking(): Promise<void> {
  if (!import.meta.env.DEV) {
    return;
  }

  if (!isMockEnabled()) {
    if ("serviceWorker" in navigator) {
      const registrations = await navigator.serviceWorker.getRegistrations();
      await Promise.all(
        registrations
          .filter((registration) =>
            registration.active?.scriptURL.includes("mockServiceWorker.js"),
          )
          .map((registration) => registration.unregister()),
      );
    }
    return;
  }

  const { worker } = await import("./browser");
  await worker.start({
    onUnhandledRequest: "bypass",
    quiet: true,
  });
}
