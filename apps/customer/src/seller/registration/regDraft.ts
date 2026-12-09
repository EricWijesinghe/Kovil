import type { Fit } from "../../api/types";
import type { SizeRow } from "../wizard/sellerApi";
import {
  createSellerDraft, putSellerProductAttributes, submitSellerProduct, updateSellerProduct,
  type ColorChoice, type SellerProductDraft, type SellerProductPatch,
} from "../wizard/sellerApi";

/** Exposure attribute groups from s-reg-6. Stored as the product's attributes object. */
export const EXPOSURE_KEYS = ["style", "season", "gender", "ageGroup", "bodyType", "material"] as const;
export type ExposureKey = (typeof EXPOSURE_KEYS)[number];

export interface RegDraft {
  title: string;
  priceKrw: number;
  description: string;
  categoryId: string;
  brand: string;
  fit: Fit;
  exposure: Record<ExposureKey, string[]>;
  tags: string[];
  /** s-reg-3: Korean sizes with cm measurements. */
  sizeChart: SizeRow[];
  /** Standard colour code (empty when the free name matches none) and the seller's free name. */
  colorCode: string;
  colorName: string;
  /** s-reg-2 stock per Korean size, for the colour x size option rows. */
  stock: Record<string, number>;
}

export const emptyExposure: Record<ExposureKey, string[]> = {
  style: [], season: [], gender: [], ageGroup: [], bodyType: [], material: [],
};

export const emptyRegDraft: RegDraft = {
  title: "", priceKrw: 0, description: "", categoryId: "", brand: "", fit: "regular",
  exposure: emptyExposure, tags: [], sizeChart: [], colorCode: "", colorName: "", stock: {},
};

/** Tags are typed comma-separated; blanks dropped. */
export const parseTags = (raw: string): string[] => raw.split(",").map((s) => s.trim()).filter((s) => s.length > 0);

/** A draft exists on the server once the create-required fields are set (title, brand, category, price). */
export const isCreatable = (d: RegDraft): boolean =>
  d.title.trim() !== "" && d.brand.trim() !== "" && d.categoryId !== "" && d.priceKrw > 0;

/** Colour link payload. An unlinked free name is not sent (the step blocks advance until it is linked). */
export const toColorChoice = (d: RegDraft): ColorChoice =>
  d.colorCode !== "" ? { code: d.colorCode, name: d.colorName.trim() || null } : { code: null, name: null };

/** One variant per Korean size in the linked colour, with the stock typed for it. Empty until linked. */
export const toVariants = (d: RegDraft): { size: string; color: string; stock: number }[] =>
  d.colorCode === "" ? [] : d.sizeChart.map((r) => ({ size: r.size, color: d.colorCode, stock: d.stock[r.size] ?? 0 }));

/**
 * shortcut: variants are omitted while no colour is linked (the server rejects an empty variant
 * list on PATCH), so a colour cleared after variants exist keeps them until a colour is linked again.
 */
const toPatch = (d: RegDraft): SellerProductPatch => {
  const variants = toVariants(d);
  return {
    title: d.title.trim(),
    brand: d.brand.trim(),
    categoryId: d.categoryId,
    priceKrw: d.priceKrw,
    fit: d.fit,
    description: d.description,
    sizeChart: d.sizeChart,
    color: toColorChoice(d),
    ...(variants.length > 0 ? { variants } : {}),
  };
};

/**
 * Exposure payload for PUT attributes. Empty groups are dropped so the server keeps its defaults.
 * Sizes and colour travel on the product PATCH (the attribute schema rejects unknown keys).
 * shortcut: tags have no attribute in the category schema yet, so they are not sent; add the
 * schema key before exposing a tag input.
 */
export const toAttributes = (d: RegDraft): Record<string, unknown> =>
  Object.fromEntries(EXPOSURE_KEYS.map((k) => [k, d.exposure[k]]).filter(([, v]) => (v as string[]).length > 0));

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
  const body: SellerProductDraft = {
    title: d.title.trim(), brand: d.brand.trim(), categoryId: d.categoryId, priceKrw: d.priceKrw,
    fit: d.fit, description: d.description, variants: [],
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
