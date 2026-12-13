import type { FeedSource } from "../home/feedApi";

export type TileBadge = "discover" | "save" | "none";

/** Discover marks exploration cards (above the card); pink save badge only when a real saving exists. */
export function tileBadge(source: FeedSource | undefined, savePct: number): TileBadge {
  if (source === "EXPLORATION") return "discover";
  return savePct > 0 ? "save" : "none";
}
