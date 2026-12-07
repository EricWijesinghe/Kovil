/** Index of the page whose left edge is nearest the scroll offset, clamped to the valid range. */
export function pageAt(offsetX: number, pageWidth: number, count: number): number {
  if (pageWidth <= 0 || count <= 0) return 0;
  const idx = Math.round(offsetX / pageWidth);
  return Math.min(count - 1, Math.max(0, idx));
}
