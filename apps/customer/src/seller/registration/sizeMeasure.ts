import type { SizeRow } from "../wizard/sellerApi";

/**
 * Mirrors backend catalog SizeConversion.TOPS (KR top size to US/EU/UK/JP). Reference only.
 * shortcut: copy of the backend table, move to a shared API response when the table grows.
 */
export const TOP_SIZE_REFERENCE: Record<string, { us: string; eu: string; uk: string; jp: string }> = {
  "44": { us: "0–2", eu: "32–34", uk: "4–6", jp: "5–7" },
  "55": { us: "4", eu: "34", uk: "6", jp: "7" },
  "66": { us: "8", eu: "36", uk: "10", jp: "9" },
  "77": { us: "12", eu: "38", uk: "14", jp: "11" },
  "88": { us: "14", eu: "40", uk: "16", jp: "13" },
};

export const CM_PER_INCH = 2.54;

/** Standard colour list. Mirrors backend ColorStandard; label comes from i18n seller.reg.color.<code>. */
export const COLOR_STANDARD = [
  { code: "black", en: "Black", ko: "블랙" },
  { code: "white", en: "White", ko: "화이트" },
  { code: "grey", en: "Grey", ko: "그레이" },
  { code: "navy", en: "Navy", ko: "네이비" },
  { code: "beige", en: "Beige", ko: "베이지" },
  { code: "brown", en: "Brown", ko: "브라운" },
  { code: "red", en: "Red", ko: "레드" },
  { code: "pink", en: "Pink", ko: "핑크" },
  { code: "blue", en: "Blue", ko: "블루" },
  { code: "green", en: "Green", ko: "그린" },
  { code: "yellow", en: "Yellow", ko: "옐로우" },
  { code: "ivory", en: "Ivory", ko: "아이보리" },
] as const;

export type ColorCode = (typeof COLOR_STANDARD)[number]["code"];

/** Free colour name to standard code, matching code, English or Korean name. Undefined when unmatched. */
export function matchColorCode(freeName: string): ColorCode | undefined {
  const key = freeName.trim().toLowerCase();
  if (key === "") return undefined;
  return COLOR_STANDARD.find((c) => c.code === key || c.en.toLowerCase() === key || c.ko === key)?.code;
}

export const toInches = (cm: number): number => Math.round((cm / CM_PER_INCH) * 10) / 10;

/** Korean sizes typed comma separated. Keeps measurements already entered for the same size. */
export function mergeSizeRows(raw: string, existing: SizeRow[]): SizeRow[] {
  const sizes = raw.split(",").map((s) => s.trim()).filter((s) => s.length > 0);
  return sizes.map((size) => existing.find((r) => r.size === size) ?? { size });
}

/** s-reg-3 measurement columns: chest (가슴단면), length (총장), shoulder (어깨), sleeve (소매). */
export const MEASURE_FIELDS = ["chestCm", "lengthCm", "shoulderCm", "sleeveCm"] as const;
export type MeasureField = (typeof MEASURE_FIELDS)[number];

export interface MissingCell {
  row: number;
  field: MeasureField;
}

/** Every measurement is required for every size row (prototype s-reg-3: any blank blocks submit). */
export function missingMeasurements(rows: SizeRow[]): MissingCell[] {
  return rows.flatMap((r, row) =>
    MEASURE_FIELDS.filter((field) => r[field] === undefined).map((field) => ({ row, field })),
  );
}

/** Error keys under seller.reg.error.*; empty means the measurement step may advance. */
export function sizeMeasureErrors(rows: SizeRow[]): string[] {
  if (rows.length === 0) return ["sizeRequired"];
  return missingMeasurements(rows).length > 0 ? ["measurementRequired"] : [];
}
