import type { Fit } from "../../api/types";
import { buildVariants, photoErrors, variantErrors, type VariantAxes } from "../wizard/productDraft";
import type { SizeRow } from "../wizard/sellerApi";
import {
  createSellerDraft, putSellerProductAttributes, submitSellerProduct, updateSellerProduct,
  type ColorChoice, type SellerProductDraft, type SellerProductPatch,
} from "../wizard/sellerApi";

/** Exposure attribute groups from s-reg-6. Stored as the product's attributes object. */
export const EXPOSURE_KEYS = ["style", "season", "gender", "ageGroup", "bodyType", "material"] as const;
export type ExposureKey = (typeof EXPOSURE_KEYS)[number];

/** Exposure key to the attribute key stored on the server (schema rows added in V10060). */
export const EXPOSURE_ATTR: Record<ExposureKey, string> = {
  style: "style", season: "season", gender: "gender", ageGroup: "age_group", bodyType: "body_type", material: "materials",
};

/** s-reg-cosmetic: mandatory cosmetics labels (화장품법). Keys are the server attribute keys. */
export const COSMETIC_KEYS = ["ingredients", "expiryPeriod", "manufacturer", "distributor", "volume", "manufactureInfo"] as const;
export type CosmeticKey = (typeof COSMETIC_KEYS)[number];
export const COSMETIC_REQUIRED: readonly CosmeticKey[] = ["ingredients", "expiryPeriod", "manufacturer", "distributor", "volume"];
export const COSMETIC_ATTR: Record<CosmeticKey, string> = {
  ingredients: "ingredients", expiryPeriod: "expiry_period", manufacturer: "manufacturer",
  distributor: "distributor", volume: "volume", manufactureInfo: "manufacture_info",
};
export const SKIN_TYPES = ["all", "dry", "oily", "sensitive"] as const;

/** Only the root beauty category carries the cosmetics labels; its children inherit them server-side. */
export const isCosmeticCategory = (slug: string): boolean => slug === "beauty";

export interface RegDraft {
  title: string;
  priceKrw: number;
  description: string;
  categoryId: string;
  /** Slug of the picked category; decides whether the cosmetics step applies. */
  categorySlug: string;
  brand: string;
  fit: Fit;
  exposure: Record<ExposureKey, string[]>;
  tags: string[];
  /** s-reg-cosmetic: mandatory label text fields and the skin types (cosmetics only). */
  cosmetic: Record<CosmeticKey, string>;
  skinTypes: string[];
  /** s-reg-3: Korean sizes with cm measurements (saved with the draft PATCH and create). */
  sizeChart: SizeRow[];
  /** Model height and worn size, shown on the product page while there are no reviews. */
  modelInfo: string;
  /** Standard colour code (empty when the free name matches none) and the seller's free name. */
  colorCode: string;
  colorName: string;
  /** s-reg-1 photos: https URLs (the contract has no upload endpoint yet). */
  photos: string[];
  /** s-reg-2 options: size and colour axes, with the stock matrix keyed by `${size}|${color}`. */
  sizes: string[];
  colors: string[];
  stock: Record<string, number>;
}

export const emptyExposure: Record<ExposureKey, string[]> = {
  style: [], season: [], gender: [], ageGroup: [], bodyType: [], material: [],
};

export const emptyCosmetic: Record<CosmeticKey, string> = {
  ingredients: "", expiryPeriod: "", manufacturer: "", distributor: "", volume: "", manufactureInfo: "",
};

export const emptyRegDraft: RegDraft = {
  title: "", priceKrw: 0, description: "", categoryId: "", categorySlug: "", brand: "", fit: "regular",
  exposure: emptyExposure, tags: [], cosmetic: emptyCosmetic, skinTypes: [], sizeChart: [], modelInfo: "", colorCode: "", colorName: "",
  photos: [], sizes: [], colors: [], stock: {},
};

/** Options step errors (i18n seller.reg.error.*): at least one size and colour, unique and within limits. */
export const optionErrors = (d: VariantAxes): string[] => variantErrors(d);

/** Photo step errors reuse the legacy rules: at least one https photo, at most the limit. */
export const photoRegErrors = (d: Pick<RegDraft, "photos">): string[] => photoErrors(d);

/** True when a required cosmetics label is empty (drives the inline field error, s-reg-cosmetic). */
export const cosmeticMissing = (d: RegDraft, key: CosmeticKey): boolean =>
  COSMETIC_REQUIRED.includes(key) && d.cosmetic[key].trim() === "";

/** Cosmetics step errors (i18n seller.reg.error.cosmetic.*): one per empty required label. */
export const cosmeticErrors = (d: RegDraft): string[] =>
  isCosmeticCategory(d.categorySlug) ? COSMETIC_REQUIRED.filter((k) => d.cosmetic[k].trim() === "").map((k) => `cosmetic.${k}`) : [];

/** Tags are typed comma-separated; blanks dropped. */
export const parseTags = (raw: string): string[] => raw.split(",").map((s) => s.trim()).filter((s) => s.length > 0);

/** A draft exists on the server once the create-required fields are set (title, brand, category, price). */
export const isCreatable = (d: RegDraft): boolean =>
  d.title.trim() !== "" && d.brand.trim() !== "" && d.categoryId !== "" && d.priceKrw > 0;

/** Colour link payload. An unlinked free name is not sent (the step blocks advance until it is linked). */
export const toColorChoice = (d: RegDraft): ColorChoice =>
  d.colorCode !== "" ? { code: d.colorCode, name: d.colorName.trim() || null } : { code: null, name: null };

/** PATCH body. Options are sent only when present: the server replaces the whole list. */
const toPatch = (d: RegDraft): SellerProductPatch => {
  const variants = buildVariants(d);
  return {
    title: d.title.trim(),
    brand: d.brand.trim(),
    categoryId: d.categoryId,
    priceKrw: d.priceKrw,
    fit: d.fit,
    description: d.description,
    images: d.photos,
    sizeChart: d.sizeChart,
    modelInfo: d.modelInfo.trim(),
    color: toColorChoice(d),
    ...(variants.length > 0 ? { variants } : {}),
  };
};

/** Attributes payload for PUT. Empty groups are dropped; cosmetics only for the beauty category. */
export const toAttributes = (d: RegDraft): Record<string, unknown> => {
  const groups = Object.fromEntries(
    EXPOSURE_KEYS.map((k) => [EXPOSURE_ATTR[k], d.exposure[k]]).filter(([, v]) => (v as string[]).length > 0),
  );
  const tags = d.tags.length > 0 ? { tags: d.tags } : {};
  if (!isCosmeticCategory(d.categorySlug)) return { ...groups, ...tags };
  const text = Object.fromEntries(COSMETIC_KEYS.map((k) => [COSMETIC_ATTR[k], d.cosmetic[k].trim()]).filter(([, v]) => v !== ""));
  const skin = d.skinTypes.length > 0 ? { skin_type: d.skinTypes } : {};
  return { ...groups, ...tags, ...text, ...skin };
};

/**
 * Saves the draft to the catalog. No id and not yet creatable returns null (kept local). No id and
 * creatable creates the DRAFT. Otherwise PATCHes the existing draft. Returns the product id.
 */
export async function saveRegDraft(token: string | undefined, productId: string | null, d: RegDraft, idempotencyKey: string): Promise<string | null> {
  if (productId) {
    await updateSellerProduct(token, productId, toPatch(d));
    return productId;
  }
  if (!isCreatable(d)) return null;
  // A draft may start with no options or photos: the submit check requires them (S-13).
  const body: SellerProductDraft = {
    title: d.title.trim(), brand: d.brand.trim(), categoryId: d.categoryId, priceKrw: d.priceKrw,
    fit: d.fit, description: d.description, variants: buildVariants(d), sizeChart: d.sizeChart, images: d.photos,
    ...(d.modelInfo.trim() ? { modelInfo: d.modelInfo.trim() } : {}),
  };
  return (await createSellerDraft(token, body, idempotencyKey)).id;
}

/** Saves the draft, then the exposure attributes, then submits for review. Returns the product id. */
export async function submitRegistration(token: string | undefined, productId: string | null, d: RegDraft, idempotencyKey: string): Promise<string> {
  const id = await saveRegDraft(token, productId, d, idempotencyKey);
  if (!id) throw new Error("registration: draft is not complete");
  await putSellerProductAttributes(token, id, toAttributes(d));
  await submitSellerProduct(token, id);
  return id;
}
