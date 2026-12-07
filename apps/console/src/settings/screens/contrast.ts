// WCAG 2.2 AA badges for the theme preview. Same maths as packages/ui/test/contrast.test.mjs (ADR-030 rev.3).
export const AA_TEXT = 4.5;
export const AA_UI = 3;

export type Rgb = readonly [number, number, number];

const HEX = /^#([0-9a-f]{6})$/i;

export function parseHex(value: string): Rgb {
  const m = HEX.exec(value);
  if (!m) throw new Error(`unsupported colour ${value}`);
  const hex = m[1] ?? "";
  return [0, 2, 4].map((i) => parseInt(hex.slice(i, i + 2), 16)) as unknown as Rgb;
}

const channel = (v: number): number => {
  const c = v / 255;
  return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
};

export const luminance = ([r, g, b]: Rgb): number => 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b);

export function contrastRatio(fg: Rgb, bg: Rgb): number {
  const sorted = [luminance(fg), luminance(bg)].sort((x, y) => y - x);
  const hi = sorted[0] ?? 0;
  const lo = sorted[1] ?? 0;
  return (hi + 0.05) / (lo + 0.05);
}

export interface PairBadge {
  readonly label: string;
  readonly ratio: number;
  readonly min: number;
  readonly pass: boolean;
}

/** One badge per text/background pair. Save is refused when any badge fails. */
export function pairBadge(label: string, fgHex: string, bgHex: string, min: number = AA_TEXT): PairBadge {
  const raw = contrastRatio(parseHex(fgHex), parseHex(bgHex));
  // Pass on the unrounded ratio so 4.499 never displays as a passing 4.50.
  return { label, ratio: Math.floor(raw * 100) / 100, min, pass: raw >= min };
}

export const canSave = (badges: readonly PairBadge[]): boolean => badges.every((b) => b.pass);
