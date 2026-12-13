/** localStorage/sessionStorage that never throws (private mode, storage disabled, native). */
type StoreKind = "localStorage" | "sessionStorage";

function store(kind: StoreKind): Storage | undefined {
  try {
    return (globalThis as unknown as Record<StoreKind, Storage | undefined>)[kind];
  } catch {
    return undefined;
  }
}

export function readItem(kind: StoreKind, key: string): string | null {
  try {
    return store(kind)?.getItem(key) ?? null;
  } catch {
    return null;
  }
}

export function writeItem(kind: StoreKind, key: string, value: string): void {
  try {
    store(kind)?.setItem(key, value);
  } catch {
    // Storage full or blocked: the prompt may show again, which is harmless.
  }
}

export const userAgent = (): string =>
  (globalThis as { navigator?: { userAgent?: string } }).navigator?.userAgent ?? "";

/** True inside the installed PWA (home-screen launch). */
export function isStandalone(): boolean {
  const g = globalThis as { matchMedia?: (q: string) => { matches: boolean }; navigator?: { standalone?: boolean } };
  return Boolean(g.navigator?.standalone) || Boolean(g.matchMedia?.("(display-mode: standalone)").matches);
}
