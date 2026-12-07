/** Optimistic counter update for the heart. Never drops below zero. */
export function toggledCount(count: number, liked: boolean): number {
  return Math.max(count + (liked ? 1 : -1), 0);
}
