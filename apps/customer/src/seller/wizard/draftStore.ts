import { emptyOnboarding, type OnboardingDraft } from "./onboarding";

export const SELLER_DRAFT_KEY = "kovil.sellerApplyDraft.v1";

interface KeyValue {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

// shortcut: native has no persistent KV dependency yet, so the draft lasts one app run there; upgrade to AsyncStorage when the native store lands.
const memory = new Map<string, string>();
const memoryKv: KeyValue = {
  getItem: (k) => memory.get(k) ?? null,
  setItem: (k, v) => { memory.set(k, v); },
  removeItem: (k) => { memory.delete(k); },
};
const backing = (): KeyValue => (globalThis as { localStorage?: KeyValue }).localStorage ?? memoryKv;

/** 임시 저장: the unsent application form, kept on this device until it is submitted. */
export function saveSellerDraft(draft: OnboardingDraft): void {
  backing().setItem(SELLER_DRAFT_KEY, JSON.stringify(draft));
}

export function readSellerDraft(): OnboardingDraft | null {
  const raw = backing().getItem(SELLER_DRAFT_KEY);
  if (!raw) return null;
  try {
    const parsed: unknown = JSON.parse(raw);
    if (typeof parsed !== "object" || parsed === null) return null;
    return { ...emptyOnboarding, ...(parsed as Partial<OnboardingDraft>) };
  } catch {
    return null;
  }
}

export function clearSellerDraft(): void {
  backing().removeItem(SELLER_DRAFT_KEY);
}
