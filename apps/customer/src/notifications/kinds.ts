import type { InboxKind, KindPreference } from "../api/commerceTypes";

/** One switch per group. A group maps onto one or more inbox kinds that it turns on or off together. */
export type KindGroup = { id: string; kinds: InboxKind[] };

export const KIND_GROUPS: KindGroup[] = [
  { id: "orders", kinds: ["ORDER", "REFUND"] },
  { id: "chat", kinds: ["CHAT"] },
  { id: "community", kinds: ["COMMUNITY_COMMENT", "QNA_ANSWER"] },
  { id: "points", kinds: ["POINTS_EARNED", "POINTS_EXPIRING"] },
  { id: "deals", kinds: ["DEAL", "FOLLOWED_SHOP"] },
];

/** A group is on only when every kind in it is on. A kind missing from the server list counts as on. */
export function groupEnabled(items: KindPreference[], group: KindGroup): boolean {
  return group.kinds.every((kind) => items.find((item) => item.kind === kind)?.enabled ?? true);
}

/** Replaces the saved kinds in place, keeping the rest of the list. */
export function mergeKinds(items: KindPreference[], saved: KindPreference[]): KindPreference[] {
  return items.map((item) => saved.find((s) => s.kind === item.kind) ?? item);
}
