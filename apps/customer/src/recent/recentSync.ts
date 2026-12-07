import type { ProductSummary } from "../api/types";
import {
  clearRecentlyViewed,
  getGuestRecentCards,
  getRecentlyViewed,
  mergeRecentlyViewed,
  recordRecentlyViewed,
  toRecentTile,
} from "../api/recent";
import { addLocalRecent } from "./localRecent";
import { clearGuestRecent, readGuestRecent, writeGuestRecent } from "./recentStore";

/** Signed in: server list. Guest: local list. Writes are best-effort at the call site. */
export async function recordView(productId: string, token: string | undefined, now: Date = new Date()): Promise<void> {
  if (token) {
    await recordRecentlyViewed(token, productId);
    return;
  }
  writeGuestRecent(addLocalRecent(readGuestRecent(), productId, now.toISOString()));
}

export async function loadRecent(token: string | undefined, lang: string): Promise<ProductSummary[]> {
  if (token) return (await getRecentlyViewed(token, lang)).items.map(toRecentTile);
  const ids = readGuestRecent().map((e) => e.id);
  if (ids.length === 0) return [];
  return (await getGuestRecentCards(ids, lang)).items.map(toRecentTile);
}

/** Folds the guest list into the account once, then drops the local copy. No-op when empty. */
export async function mergeGuestOnLogin(token: string, lang: string): Promise<void> {
  const local = readGuestRecent();
  if (local.length === 0) return;
  await mergeRecentlyViewed(token, local.map((e) => ({ productId: e.id, viewedAt: e.viewedAt })), lang);
  clearGuestRecent();
}

export async function clearRecent(token: string | undefined): Promise<void> {
  clearGuestRecent();
  if (token) await clearRecentlyViewed(token);
}
