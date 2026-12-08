const CM_PER_INCH = 2.54;

// Mirrors packages/ui formatCmInch (web cannot import @kovil/ui: it pulls react-native). Inch is For reference (C-25).
export function formatCmInch(cm: number): string {
  if (!Number.isFinite(cm) || cm < 0) throw new RangeError(`Measurement must be a non-negative number, got ${cm}`);
  const inch = Math.round((cm / CM_PER_INCH) * 10) / 10;
  return `${cm} cm / ${inch} in`;
}
