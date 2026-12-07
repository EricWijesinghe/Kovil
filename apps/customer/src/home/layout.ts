import { space } from "@kovil/ui";

/** Columns on phones vs wide web (matches the catalog grid breakpoint). */
export const WIDE_BREAKPOINT = 900;
export const CONTENT_MAX_WIDTH = 1100;

export function gridColumns(width: number): number {
  return width >= WIDE_BREAKPOINT ? 4 : 2;
}

export function tileWidth(viewport: number, cols: number): number {
  const content = Math.min(viewport, CONTENT_MAX_WIDTH);
  return (content - space.lg * 2 - space.md * (cols - 1)) / cols;
}
