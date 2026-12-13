import { apiRequest } from "../api/client";

/** What this browser can do for order alerts (c-notif-settings, C-15). */
export type WebPushState = "unsupported" | "browser" | "blocked" | "off" | "on";

interface PushEnv {
  standalone: boolean;
  hasPush: boolean;
  permission: NotificationPermission | undefined;
  subscribed: boolean;
}

/**
 * Only the installed app (home-screen PWA) gets web push; a plain browser tab keeps email alerts,
 * matching the prototype note. iOS exposes PushManager only once installed.
 */
export function webPushState(env: PushEnv): WebPushState {
  if (!env.hasPush || env.permission === undefined) return "unsupported";
  if (!env.standalone) return "browser";
  if (env.permission === "denied") return "blocked";
  return env.permission === "granted" && env.subscribed ? "on" : "off";
}

/** VAPID public key (base64url) to the bytes PushManager.subscribe expects. */
export function applicationServerKey(base64url: string): Uint8Array<ArrayBuffer> {
  const padded = base64url.replace(/-/g, "+").replace(/_/g, "/") + "=".repeat((4 - (base64url.length % 4)) % 4);
  const raw = atob(padded);
  const out = new Uint8Array(new ArrayBuffer(raw.length));
  for (let i = 0; i < raw.length; i += 1) out[i] = raw.charCodeAt(i);
  return out;
}

function isStandalone(): boolean {
  if (typeof window === "undefined") return false;
  const nav = window.navigator as Navigator & { standalone?: boolean };
  return nav.standalone === true || window.matchMedia?.("(display-mode: standalone)").matches === true;
}

async function registration(): Promise<ServiceWorkerRegistration | undefined> {
  if (typeof navigator === "undefined" || !("serviceWorker" in navigator)) return undefined;
  return navigator.serviceWorker.ready;
}

export async function readWebPushState(): Promise<WebPushState> {
  const hasPush = typeof window !== "undefined" && "PushManager" in window && "serviceWorker" in navigator;
  const permission = typeof Notification === "undefined" ? undefined : Notification.permission;
  const reg = hasPush ? await registration() : undefined;
  const subscribed = reg ? (await reg.pushManager.getSubscription()) !== null : false;
  return webPushState({ standalone: isStandalone(), hasPush, permission, subscribed });
}

/**
 * Subscribes this installed app and stores the subscription for the user.
 * `prompt` asks for permission (needs a tap); without it, only refreshes an existing grant.
 * Returns the server id, or undefined when the server has no VAPID key or the user declined.
 */
export async function enableWebPush(
  accessToken: string,
  locale: string,
  { prompt }: { prompt: boolean },
): Promise<number | undefined> {
  if (!isStandalone() || typeof Notification === "undefined") return undefined;
  const reg = await registration();
  if (!reg) return undefined;
  const granted = Notification.permission === "granted" || (prompt && (await Notification.requestPermission()) === "granted");
  if (!granted) return undefined;
  const { publicKey } = await apiRequest<{ publicKey: string | null }>("/v1/web-push/key");
  if (!publicKey) return undefined;
  const sub =
    (await reg.pushManager.getSubscription()) ??
    (await reg.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: applicationServerKey(publicKey) }));
  const json = sub.toJSON();
  const res = await apiRequest<{ id: number }>("/v1/me/web-push-subscriptions", {
    method: "POST",
    token: accessToken,
    body: { endpoint: json.endpoint, keys: json.keys, locale: locale.split("-")[0] },
  });
  return res.id;
}

/** Call on logout, before the access token is dropped. The browser keeps its subscription for the next account. */
export async function disableWebPush(accessToken: string, id: number): Promise<void> {
  await apiRequest<void>(`/v1/me/web-push-subscriptions/${id}`, { method: "DELETE", token: accessToken });
}
