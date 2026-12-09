/** Cart count shown on the header icon; null hides the badge. */
export function cartBadgeLabel(count: number): string | null {
  if (count <= 0) return null;
  return count > 99 ? "99+" : String(count);
}
