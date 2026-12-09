export type TileBadgeKind = "discover" | "best" | "new";

/** Badges for a feed card in display order. Only BEST and NEW carry the design-v1.3 colours; discover is the explore-feed tag. */
export function tileBadges(p: {
  isNew?: boolean | undefined;
  isBest?: boolean | undefined;
  source?: string | undefined;
}): TileBadgeKind[] {
  return [
    ...(p.source === "EXPLORATION" ? (["discover"] as const) : []),
    ...(p.isBest ? (["best"] as const) : []),
    ...(p.isNew ? (["new"] as const) : []),
  ];
}
