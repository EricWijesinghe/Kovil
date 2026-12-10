import { parseWholeNumber } from "../productRules";
import type { AttributeSpec, SizeRow } from "./registrationApi";
import type { RegDraft } from "./RegistrationContext";
import { parseCm, type RegMeasure } from "./registrationRules";

/** Mirrors the SellerProductDraft fit enum. */
export const FITS = ["slim", "regular", "relaxed", "oversized"] as const;
export type Fit = (typeof FITS)[number];

export interface RegExposure {
  readonly priceKrw: string;
  readonly compareAtKrw: string;
  readonly fit: string;
  readonly originCountry: string;
}

export const EMPTY_EXPOSURE: RegExposure = { priceKrw: "", compareAtKrw: "", fit: "", originCountry: "" };

export type ExposureProblem = "price" | "compareAt" | "fit" | "originCountry";

/** First listing rule broken, or null. Price is a positive whole KRW; compare-at, when set, is not below price. */
export function exposureProblem(e: RegExposure): ExposureProblem | null {
  const price = parseWholeNumber(e.priceKrw);
  if (price === null || price <= 0) return "price";
  if (e.compareAtKrw.trim() !== "") {
    const compare = parseWholeNumber(e.compareAtKrw);
    if (compare === null || compare < price) return "compareAt";
  }
  if (!(FITS as readonly string[]).includes(e.fit)) return "fit";
  if (e.originCountry !== "" && !/^[A-Z]{2}$/.test(e.originCountry)) return "originCountry";
  return null;
}

/** One SizeRow per size with the chest and length it needs; waist is included only when entered. */
export function measurementRows(sizes: readonly string[], measures: Readonly<Record<string, RegMeasure>>): readonly SizeRow[] {
  return sizes.map((size) => {
    const m = measures[size];
    const waist = parseCm(m?.waistCm ?? "");
    return {
      size,
      chestCm: parseCm(m?.chestCm ?? "") ?? 0,
      lengthCm: parseCm(m?.lengthCm ?? "") ?? 0,
      ...(waist === null ? {} : { waistCm: waist }),
    };
  });
}

export interface DraftBody {
  readonly title: string;
  readonly description?: string;
  readonly brand: string;
  readonly categoryId: string;
  readonly priceKrw: number;
  readonly compareAtKrw?: number;
  readonly fit: Fit;
  readonly originCountry?: string;
  readonly variants: readonly { readonly size: string; readonly color: string; readonly stock: number }[];
  readonly sizeChart: readonly SizeRow[];
  readonly images: readonly string[];
}

/** SellerProductDraft body. Assumes `exposureProblem` and the earlier step rules already passed. */
export function buildDraftBody(draft: RegDraft, exposure: RegExposure, sizeChart: readonly SizeRow[]): DraftBody {
  const { basic, variants, images } = draft;
  const compare = parseWholeNumber(exposure.compareAtKrw);
  const description = basic.description.trim();
  return {
    title: basic.title.trim(),
    ...(description === "" ? {} : { description: basic.description }),
    brand: basic.brand.trim(),
    categoryId: basic.categoryId,
    priceKrw: parseWholeNumber(exposure.priceKrw) ?? 0,
    ...(compare === null ? {} : { compareAtKrw: compare }),
    fit: exposure.fit as Fit,
    ...(exposure.originCountry === "" ? {} : { originCountry: exposure.originCountry }),
    variants: variants.map((v) => ({ size: v.size.trim(), color: v.color.trim(), stock: parseWholeNumber(v.stock) ?? 0 })),
    sizeChart,
    images,
  };
}

/** Labelling values for PUT /attributes: BOOL goes out as a boolean, blank optional keys are dropped. */
export function attributeBody(specs: readonly Pick<AttributeSpec, "key" | "valueType">[], values: Readonly<Record<string, string>>): Record<string, string | boolean> {
  const out: Record<string, string | boolean> = {};
  for (const spec of specs) {
    const raw = (values[spec.key] ?? "").trim();
    if (raw === "") continue;
    out[spec.key] = spec.valueType === "BOOL" ? raw === "true" : raw;
  }
  return out;
}
