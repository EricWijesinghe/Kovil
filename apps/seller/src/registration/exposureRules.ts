import { parseWholeNumber } from "../productRules";
import type { AttributeSpec, SizeRow } from "./registrationApi";
import type { RegDraft } from "./RegistrationContext";
import { parseCm, type RegMeasure } from "./registrationRules";
import { shippingBody, type ShippingOptions } from "./shippingRules";

/**
 * Prototype s-reg-6 chip groups, in screen order. Values are the stored attribute values (shared with the
 * app's ExposureRegStep so both surfaces feed the recommender the same vocabulary); labels come from i18n.
 */
export const EXPOSURE_GROUPS = {
  style: ["minimal", "casual", "lovely", "street", "office"],
  season: ["spring", "summer", "autumn", "winter"],
  gender: ["female", "male", "unisex"],
  ageGroup: ["teens", "twenties", "thirties", "forties"],
  bodyType: ["slim", "regular", "curvy", "tall", "petite"],
  material: ["wool", "cotton", "poly", "leather", "knit"],
} as const;

export type ExposureGroup = keyof typeof EXPOSURE_GROUPS;
export const EXPOSURE_GROUP_KEYS = Object.keys(EXPOSURE_GROUPS) as readonly ExposureGroup[];

/** Group to the TEXT_LIST attribute key stored on every root category (V10060). */
export const EXPOSURE_ATTR: Readonly<Record<ExposureGroup, string>> = {
  style: "style",
  season: "season",
  gender: "gender",
  ageGroup: "age_group",
  bodyType: "body_type",
  material: "materials",
};
export const TAGS_ATTR = "tags";
const EXPOSURE_ATTR_KEYS: ReadonlySet<string> = new Set([...Object.values(EXPOSURE_ATTR), TAGS_ATTR]);

/** Mirrors the TEXT_LIST server limits closely enough to keep a typo from failing the submit. */
export const MAX_TAGS = 20;
export const MAX_TAG_LENGTH = 40;

export interface RegExposure {
  readonly picks: Readonly<Record<ExposureGroup, readonly string[]>>;
  /** Raw tag input, e.g. "#숏자켓 #울자켓 boxy". */
  readonly tags: string;
}

export const EMPTY_EXPOSURE: RegExposure = {
  picks: { style: [], season: [], gender: [], ageGroup: [], bodyType: [], material: [] },
  tags: "",
};

/** Returns a new exposure with the value switched on or off in its group. */
export function togglePick(exposure: RegExposure, group: ExposureGroup, value: string): RegExposure {
  const current = exposure.picks[group];
  const next = current.includes(value) ? current.filter((v) => v !== value) : [...current, value];
  return { ...exposure, picks: { ...exposure.picks, [group]: next } };
}

/** Tags split on spaces, commas or '#'; blanks and repeats dropped, first spelling kept. */
export function parseTags(raw: string): readonly string[] {
  const out: string[] = [];
  for (const part of raw.split(/[\s,#]+/)) {
    const tag = part.trim();
    if (tag !== "" && !out.some((t) => t.toLowerCase() === tag.toLowerCase())) out.push(tag);
  }
  return out;
}

export type TagProblem = "tooMany" | "tooLong";

export function tagProblem(raw: string): TagProblem | null {
  const tags = parseTags(raw);
  if (tags.length > MAX_TAGS) return "tooMany";
  if (tags.some((t) => t.length > MAX_TAG_LENGTH)) return "tooLong";
  return null;
}

/** Labelling specs only: the shared exposure keys every root category carries are not labels. */
export function labellingSpecs<T extends Pick<AttributeSpec, "key">>(specs: readonly T[]): readonly T[] {
  return specs.filter((s) => !EXPOSURE_ATTR_KEYS.has(s.key));
}

export type AttributeValue = string | boolean | readonly string[];

/** Labelling values: BOOL as a boolean, TEXT_LIST split on commas, blank keys dropped. */
export function attributeBody(
  specs: readonly Pick<AttributeSpec, "key" | "valueType">[],
  values: Readonly<Record<string, string>>,
): Record<string, AttributeValue> {
  const out: Record<string, AttributeValue> = {};
  for (const spec of specs) {
    const raw = (values[spec.key] ?? "").trim();
    if (raw === "") continue;
    if (spec.valueType === "BOOL") out[spec.key] = raw === "true";
    else if (spec.valueType === "TEXT_LIST") out[spec.key] = raw.split(",").map((v) => v.trim()).filter((v) => v !== "");
    else out[spec.key] = raw;
  }
  return out;
}

/** Exposure groups and tags as attribute values; empty groups are left out. */
export function exposureAttributes(exposure: RegExposure): Record<string, AttributeValue> {
  const out: Record<string, AttributeValue> = {};
  for (const group of EXPOSURE_GROUP_KEYS) {
    if (exposure.picks[group].length > 0) out[EXPOSURE_ATTR[group]] = exposure.picks[group];
  }
  const tags = parseTags(exposure.tags);
  if (tags.length > 0) out[TAGS_ATTR] = tags;
  return out;
}

function cm<K extends "chestCm" | "waistCm" | "lengthCm">(key: K, raw: string | undefined): Partial<Record<K, number>> {
  const value = parseCm(raw ?? "");
  return value === null ? {} : ({ [key]: value } as Partial<Record<K, number>>);
}

/** One SizeRow per size; measurements are optional, so only the values entered are sent. */
export function measurementRows(sizes: readonly string[], measures: Readonly<Record<string, RegMeasure>>): readonly SizeRow[] {
  return sizes.map((size) => {
    const m = measures[size];
    return {
      size,
      ...cm("chestCm", m?.chestCm),
      ...cm("waistCm", m?.waistCm),
      ...cm("lengthCm", m?.lengthCm),
    };
  });
}

/** The prototype has no fit picker; the app wizard stores the same default. */
export const DEFAULT_FIT = "regular";

export interface DraftBody {
  readonly title: string;
  readonly description?: string;
  readonly brand: string;
  readonly categoryId: string;
  readonly priceKrw: number;
  readonly fit: typeof DEFAULT_FIT;
  readonly variants: readonly { readonly size: string; readonly color: string; readonly stock: number }[];
  readonly sizeChart: readonly SizeRow[];
  readonly images: readonly string[];
  readonly shipping: ShippingOptions;
}

/** SellerProductDraft body (also a valid SellerProductPatch). Assumes the step 1-3 rules already passed. */
export function buildDraftBody(draft: RegDraft, sizeChart: readonly SizeRow[]): DraftBody {
  const { basic, variants, images } = draft;
  const description = basic.description.trim();
  return {
    title: basic.title.trim(),
    ...(description === "" ? {} : { description: basic.description }),
    brand: basic.brand.trim(),
    categoryId: basic.categoryId,
    priceKrw: parseWholeNumber(basic.priceKrw) ?? 0,
    fit: DEFAULT_FIT,
    variants: variants.map((v) => ({ size: v.size.trim(), color: v.color.trim(), stock: parseWholeNumber(v.stock) ?? 0 })),
    sizeChart,
    images,
    shipping: shippingBody(draft.shipping),
  };
}
