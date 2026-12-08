export interface ConnectivitySource {
  readonly onLine: boolean;
  addEventListener(type: "online" | "offline", listener: () => void): void;
  removeEventListener(type: "online" | "offline", listener: () => void): void;
}

/** Browser window connectivity. Native has no window event target, so this is undefined there. */
export function browserConnectivity(): ConnectivitySource | undefined {
  const win = (globalThis as { window?: Partial<ConnectivitySource> }).window;
  return win && typeof win.addEventListener === "function" && typeof win.removeEventListener === "function"
    ? (win as ConnectivitySource)
    : undefined;
}

/** Native builds have no connectivity source, so they count as online and the offline state never shows. */
export function readOnline(source: ConnectivitySource | undefined): boolean {
  return source?.onLine ?? true;
}

/** Calls onChange on each online/offline transition. Returns the unsubscribe function. */
export function subscribeOnline(source: ConnectivitySource, onChange: (online: boolean) => void): () => void {
  const goOnline = () => onChange(true);
  const goOffline = () => onChange(false);
  source.addEventListener("online", goOnline);
  source.addEventListener("offline", goOffline);
  return () => {
    source.removeEventListener("online", goOnline);
    source.removeEventListener("offline", goOffline);
  };
}
