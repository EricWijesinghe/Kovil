import type { BodyShape, FitProfile, FitProfileRequest, SizeRecommendation } from "./fitApi";

export const HEIGHT_RANGE = { min: 100, max: 250 } as const;
export const WEIGHT_RANGE = { min: 25, max: 300 } as const;
export const BODY_SHAPES: readonly BodyShape[] = ["SLIM", "AVERAGE", "ATHLETIC", "CURVY", "PLUS"];

export interface UsualSizeRow {
  category: string;
  size: string;
}

export interface FitFormInput {
  bodyOptIn: boolean;
  height: string;
  weight: string;
  bodyShape: BodyShape | null;
  usualSizes: UsualSizeRow[];
}

export interface FitFormErrors {
  height?: true;
  weight?: true;
  usualSizes?: true;
}

const isBlank = (s: string) => s.trim() === "";

function inRange(raw: string, range: { min: number; max: number }): boolean {
  const n = Number(raw.trim());
  return Number.isInteger(n) && n >= range.min && n <= range.max;
}

/** Rows with both fields empty are ignored; a half-filled row is an error. */
function usualSizesValid(rows: UsualSizeRow[]): boolean {
  return rows.every((r) => isBlank(r.category) === isBlank(r.size));
}

/** Metric fields are checked only when opted in; blank means "not given". */
export function validateFitForm(input: FitFormInput): FitFormErrors {
  const errors: FitFormErrors = {};
  if (input.bodyOptIn && !isBlank(input.height) && !inRange(input.height, HEIGHT_RANGE)) errors.height = true;
  if (input.bodyOptIn && !isBlank(input.weight) && !inRange(input.weight, WEIGHT_RANGE)) errors.weight = true;
  if (!usualSizesValid(input.usualSizes)) errors.usualSizes = true;
  return errors;
}

const optionalInt = (raw: string) => (isBlank(raw) ? null : Number(raw.trim()));

/** Builds the PUT body. Metrics are dropped server-side too, but never sent unless opted in. */
export function toFitRequest(input: FitFormInput): FitProfileRequest {
  const usualSizes: Record<string, string> = {};
  for (const r of input.usualSizes) {
    if (!isBlank(r.category) && !isBlank(r.size)) usualSizes[r.category.trim()] = r.size.trim();
  }
  return {
    bodyOptIn: input.bodyOptIn,
    heightCm: input.bodyOptIn ? optionalInt(input.height) : null,
    weightKg: input.bodyOptIn ? optionalInt(input.weight) : null,
    bodyShape: input.bodyShape,
    usualSizes,
  };
}

export function fromFitProfile(p: FitProfile): FitFormInput {
  return {
    bodyOptIn: p.bodyOptIn,
    height: p.heightCm === null ? "" : String(p.heightCm),
    weight: p.weightKg === null ? "" : String(p.weightKg),
    bodyShape: p.bodyShape,
    usualSizes: Object.entries(p.usualSizes).map(([category, size]) => ({ category, size })),
  };
}

export interface RecommendationText {
  key: "fit.recommend.none" | "fit.recommend.sizeOnly" | "fit.recommend.withConfidence";
  args?: Record<string, string | number>;
}

/** Picks the badge copy. Confidence is shown only when the buyer sample was big enough. */
export function describeRecommendation(rec: SizeRecommendation): RecommendationText {
  if (rec.size === null) return { key: "fit.recommend.none" };
  if (rec.confidencePercent === null) return { key: "fit.recommend.sizeOnly", args: { size: rec.size } };
  return {
    key: "fit.recommend.withConfidence",
    args: { size: rec.size, pct: rec.confidencePercent, count: rec.sampleSize },
  };
}

/** Size the search filter starts on: the first saved usual size, or undefined when the survey has none. */
export function primaryUsualSize(usualSizes: Record<string, string>): string | undefined {
  return Object.values(usualSizes).map((s) => s.trim()).find((s) => s !== "");
}
