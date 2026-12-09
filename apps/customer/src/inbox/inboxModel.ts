import type { IconName } from "@kovil/ui";
import type { InboxKind } from "../api/commerceTypes";

/** Inbox wire shapes and pure list helpers. Mirrors notify InboxDtos; no I/O here. */
export type InboxItem = {
  id: string;
  kind: InboxKind;
  category: "SERVICE" | "MARKETING";
  title: string;
  body: string;
  deepLink: string | null;
  createdAt: string;
  read: boolean;
  /** Product photo for wishlist deal rows; null otherwise. */
  imageUrl?: string | null;
  /** Discount rate (1 to 99) shown in pink on wishlist deal rows; null otherwise. */
  discountPercent?: number | null;
};

export type InboxPage = { items: InboxItem[]; unreadCount: number; nextCursor: string | null };

export const BADGE_CAP = 99;

/** Line icon per inbox family, so each row reads by type. */
export const KIND_ICON: Record<InboxItem["kind"], IconName> = {
  ORDER: "truck",
  QNA_ANSWER: "chat",
  DEAL: "heart",
  FOLLOWED_SHOP: "star",
  REFUND: "wallet",
  CHAT: "chat",
  COMMUNITY_COMMENT: "chat",
  POINTS_EARNED: "points",
  POINTS_EXPIRING: "points",
};

/** Bell badge text: null hides the badge, values above the cap read "99+". */
export function badgeLabel(count: number): string | null {
  if (count <= 0) return null;
  return count > BADGE_CAP ? `${BADGE_CAP}+` : String(count);
}

/** Only in-app paths pass. A server value can never navigate off-app or to a protocol-relative URL. */
export function safeRoute(link: string | null): string | null {
  if (!link || !link.startsWith("/") || link.startsWith("//")) return null;
  return link;
}

/** Appends a later page, dropping ids already shown (a new item can shift the cursor window). */
export function appendPage(current: InboxItem[], next: InboxItem[]): InboxItem[] {
  const seen = new Set(current.map((item) => item.id));
  return [...current, ...next.filter((item) => !seen.has(item.id))];
}

export function markItemRead(items: InboxItem[], id: string): InboxItem[] {
  return items.map((item) => (item.id === id && !item.read ? { ...item, read: true } : item));
}

export function markAllItemsRead(items: InboxItem[]): InboxItem[] {
  return items.map((item) => (item.read ? item : { ...item, read: true }));
}
