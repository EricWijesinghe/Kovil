/** Pants waist rows for the quiz size step (prototype c-quiz-3): waist in inches with the Korean size. */
export interface WaistReference {
  waist: string;
  kr: string;
}

export const WAIST_REFERENCE: readonly WaistReference[] = [
  { waist: "24", kr: "S" },
  { waist: "26", kr: "M" },
  { waist: "28", kr: "L" },
  { waist: "30", kr: "XL" },
];

export const MIN_HEIGHT_CM = 100;
export const MAX_HEIGHT_CM = 250;
const CM_PER_INCH = 2.54;
const INCHES_PER_FOOT = 12;

export const waistLabel = (w: WaistReference): string => `${w.waist} (KR ${w.kr})`;

/** Optional height: whole centimetres between 100 and 250, else null (the server enforces the same range). */
export function parseHeightCm(text: string): number | null {
  const trimmed = text.trim();
  if (!/^\d{3}$/.test(trimmed)) return null;
  const cm = Number(trimmed);
  return cm >= MIN_HEIGHT_CM && cm <= MAX_HEIGHT_CM ? cm : null;
}

export function cmToFeetInches(cm: number): string {
  const inches = Math.round(cm / CM_PER_INCH);
  return `${Math.floor(inches / INCHES_PER_FOOT)}'${inches % INCHES_PER_FOOT}"`;
}
