import { space } from "@kovil/ui";

/** Home grid: 3 columns on phones (prototype c-home .grid3), 4 on wide web. */
export const WIDE_BREAKPOINT = 900;
export const PHONE_COLUMNS = 3;
export const WIDE_COLUMNS = 4;
export const CONTENT_MAX_WIDTH = 1100;

export function gridColumns(width: number): number {
  return width >= WIDE_BREAKPOINT ? WIDE_COLUMNS : PHONE_COLUMNS;
}

export function tileWidth(viewport: number, cols: number): number {
  const content = Math.min(viewport, CONTENT_MAX_WIDTH);
  return (content - space.lg * 2 - space.md * (cols - 1)) / cols;
}
