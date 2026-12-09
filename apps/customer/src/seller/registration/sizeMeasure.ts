import type { SizeRow } from "../wizard/sellerApi";

/**
 * Mirrors backend catalog SizeConversion.TOPS (KR top size to US/EU/UK/JP). Reference only.
 * shortcut: copy of the backend table, move to a shared API response when the table grows.
 */
export const TOP_SIZE_REFERENCE: Record<string, { us: string; eu: string; uk: string; jp: string }> = {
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

/** Standard Korean sizes offered as chips (prototype s-reg-2). FREE has no conversion reference. */
export const KR_SIZES = ["44", "55", "66", "77", "88", "FREE"] as const;

const sizeOrder = (size: string): number => {
  const index = (KR_SIZES as readonly string[]).indexOf(size);
  return index < 0 ? KR_SIZES.length : index;
};

/** Selects or clears one Korean size. Kept sizes keep their measurements and the standard order. */
export function toggleSize(rows: readonly SizeRow[], size: string): SizeRow[] {
  const selected = rows.some((r) => r.size === size)
    ? rows.filter((r) => r.size !== size)
    : [...rows, { size }];
  return [...selected].sort((a, b) => sizeOrder(a.size) - sizeOrder(b.size));
}

export interface MissingCell {
  row: number;
  field: "chestCm" | "lengthCm";
}

/** Chest and length are required for every size row (prototype s-reg-3: any blank blocks submit). */
export function missingMeasurements(rows: SizeRow[]): MissingCell[] {
  return rows.flatMap((r, row) =>
    (["chestCm", "lengthCm"] as const).filter((field) => r[field] === undefined).map((field) => ({ row, field })),
  );
}

/** Error keys under seller.reg.error.*; empty means the measurement step may advance. */
export function sizeMeasureErrors(rows: SizeRow[]): string[] {
  if (rows.length === 0) return ["sizeRequired"];
  return missingMeasurements(rows).length > 0 ? ["measurementRequired"] : [];
}
