export const CONTENT_MAX_WIDTH = 1100;
/** Picked-for-you feed: three columns on every width, 6 px gap (design v1.3, P2-1). */
export const FEED_COLUMNS = 3;
export const FEED_GAP = 6;

/** Tile width for the feed; `sidePadding` is the list's horizontal padding on each side. */
export function tileWidth(viewport: number, sidePadding: number): number {
  const content = Math.min(viewport, CONTENT_MAX_WIDTH);
  return (content - sidePadding * 2 - FEED_GAP * (FEED_COLUMNS - 1)) / FEED_COLUMNS;
}
