import type { Fit } from "../../api/types";
import {
  createSellerDraft, putSellerProductAttributes, submitSellerProduct, updateSellerProduct,
  type SellerProductDraft, type SellerProductPatch,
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
}

export const emptyExposure: Record<ExposureKey, string[]> = {
  style: [], season: [], gender: [], ageGroup: [], bodyType: [], material: [],
};

export const emptyRegDraft: RegDraft = {
  title: "", priceKrw: 0, description: "", categoryId: "", brand: "", fit: "regular",
  exposure: emptyExposure, tags: [],
};

/** Tags are typed comma-separated; blanks dropped. */
export const parseTags = (raw: string): string[] => raw.split(",").map((s) => s.trim()).filter((s) => s.length > 0);

/** Keeps a wizard index inside the registry bounds. */
export const clampStep = (index: number, total: number): number => Math.min(Math.max(index, 0), total - 1);

/** A draft exists on the server once the create-required fields are set (title, brand, category, price). */
export const isCreatable = (d: RegDraft): boolean =>
  d.title.trim() !== "" && d.brand.trim() !== "" && d.categoryId !== "" && d.priceKrw > 0;

const toPatch = (d: RegDraft): SellerProductPatch => ({
  title: d.title.trim(),
  brand: d.brand.trim(),
  categoryId: d.categoryId,
  priceKrw: d.priceKrw,
  fit: d.fit,
  description: d.description,
});

/** Exposure payload for PUT attributes. Empty groups are dropped so the server keeps its defaults. */
export const toAttributes = (d: RegDraft): Record<string, unknown> => {
  const groups = Object.fromEntries(EXPOSURE_KEYS.map((k) => [k, d.exposure[k]]).filter(([, v]) => (v as string[]).length > 0));
  return d.tags.length > 0 ? { ...groups, tags: d.tags } : groups;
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
