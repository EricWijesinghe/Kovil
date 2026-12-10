import { apiRequest } from "../../api/client";
import type { Fit } from "../../api/types";

/** Mirrors openapi.yaml SellerApplicationDraft (only fields the wizard collects). */
export interface SellerApplicationDraft {
  businessType: "INDIVIDUAL" | "CORP";
  displayName: string;
  regNo: string;
  salesRegNo?: string;
  representative: string;
  contact: string;
  address: { road: string; postalCode: string; detail?: string };
}

/** Mirrors openapi.yaml SizeRow (cm). */
export interface SizeRow {
  size: string;
  chestCm?: number;
  waistCm?: number;
  lengthCm?: number;
}

/** Mirrors openapi.yaml SellerProductDraft. Title is the ko value; no en/price-per-variant fields exist yet. */
export interface SellerProductDraft {
  title: string;
  brand: string;
  categoryId: string;
  priceKrw: number;
  fit: Fit;
  description?: string;
  originCountry?: string;
  compareAtKrw?: number;
  variants: { size: string; color: string; stock: number }[];
  sizeChart?: SizeRow[];
  images?: string[];
  modelInfo?: string;
}

export interface SellerProductRef {
  id: string;
  status: "DRAFT" | "PENDING_REVIEW" | "REJECTED" | "LIVE" | "PAUSED" | "DELISTED" | "TAKEN_DOWN";
  reviewNote: string | null;
  version: string;
}

export const applyForSeller = (token: string | undefined, body: SellerApplicationDraft, idempotencyKey: string) =>
  apiRequest<{ id: string; status: string }>("/v1/seller-applications", { method: "POST", token, body, idempotencyKey });

export const createSellerDraft = (token: string | undefined, body: SellerProductDraft, idempotencyKey: string) =>
  apiRequest<SellerProductRef>("/v1/seller/products", { method: "POST", token, body, idempotencyKey });

export const getSellerProduct = (token: string | undefined, id: string) =>
  apiRequest<SellerProductRef>(`/v1/seller/products/${encodeURIComponent(id)}`, { token });

/** DRAFT or REJECTED to PENDING_REVIEW. Illegal transitions answer 409 ILLEGAL_TRANSITION. */
export const submitSellerProduct = (token: string | undefined, id: string) =>
  apiRequest<SellerProductRef>(`/v1/seller/products/${encodeURIComponent(id)}/submit`, { method: "POST", token });

/** Standard colour link. Both null clears the colour; a free name needs its standard code. */
export interface ColorChoice {
  code: string | null;
  name: string | null;
}

/** Mirrors openapi.yaml SizeConversionRow (reference ranges, for reference only). */
export interface SizeConversionRow {
  kr: string;
  us: string;
  eu: string;
  uk: string;
  jp: string;
}

/** Partial edit of a DRAFT or REJECTED product (LIVE edits go through review). */
export interface SellerProductPatch {
  title?: string;
  description?: string;
  priceKrw?: number;
  brand?: string;
  categoryId?: string;
  fit?: Fit;
  /** Sent only when there are options: the server replaces the whole list. */
  variants?: { size: string; color: string; stock: number }[];
  sizeChart?: SizeRow[];
  images?: string[];
  /** Empty string clears it. */
  modelInfo?: string;
  color?: ColorChoice;
}

export const updateSellerProduct = (token: string | undefined, id: string, body: SellerProductPatch) =>
  apiRequest<SellerProductRef>(`/v1/seller/products/${encodeURIComponent(id)}`, { method: "PATCH", token, body });

/** Replaces the exposure attributes (style, season, tags...) after server schema validation. */
export const putSellerProductAttributes = (token: string | undefined, id: string, attributes: Record<string, unknown>) =>
  apiRequest<unknown>(`/v1/seller/products/${encodeURIComponent(id)}/attributes`, { method: "PUT", token, body: { attributes } });

/** Public reference table: Korean top sizes to US, EU, UK, JP ranges. */
export const getSizeConversions = () =>
  apiRequest<SizeConversionRow[]>("/v1/size-conversions/tops", {});

/** Seller translation review. lang is "en" in the MVP. */
export interface TranslationView {
  lang: string;
  titleSource: string;
  titleAuto: string | null;
  titleEdited: string | null;
  descriptionSource: string | null;
  descriptionAuto: string | null;
  descriptionEdited: string | null;
}

export interface ImageTranslation {
  imageId: number;
  sourceUrl: string;
  translatedUrl: string | null;
  status: "TRANSLATED" | "UNAVAILABLE" | "SKIPPED" | null;
}

const productPath = (id: string) => `/v1/seller/products/${encodeURIComponent(id)}`;

export const getProductTranslation = (token: string | undefined, id: string, lang: string) =>
  apiRequest<TranslationView>(`${productPath(id)}/translations/${lang}`, { token });

/** Blank title or description reverts that field to the machine text. */
export const editProductTranslation = (token: string | undefined, id: string, lang: string, body: { title?: string; description?: string }) =>
  apiRequest<TranslationView>(`${productPath(id)}/translations/${lang}`, { method: "PATCH", token, body });

export const listImageTranslations = (token: string | undefined, id: string, lang: string) =>
  apiRequest<ImageTranslation[]>(`${productPath(id)}/image-translations/${lang}`, { token });

export const retranslateImage = (token: string | undefined, id: string, lang: string, imageId: number) =>
  apiRequest<ImageTranslation>(`${productPath(id)}/image-translations/${lang}/${imageId}/retranslate`, { method: "POST", token });

export const skipImageTranslation = (token: string | undefined, id: string, lang: string, imageId: number) =>
  apiRequest<ImageTranslation>(`${productPath(id)}/image-translations/${lang}/${imageId}/skip`, { method: "POST", token });
