/** Bar width as a CSS percentage for a 0..1 share, clamped so bad input never overflows the track. */
export const nationalityBarPercent = (share: number): string => {
  const clamped = Math.min(1, Math.max(0, share));
  return `${(clamped * 100).toFixed(1)}%`;
};
