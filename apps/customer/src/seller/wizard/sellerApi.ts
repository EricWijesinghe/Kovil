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
  variants: { size: string; color: string; colorStandard?: string; stock: number }[];
  sizeChart?: SizeRow[];
  images?: string[];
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

/** Partial edit of a DRAFT or REJECTED product (LIVE edits go through review). */
export interface SellerProductPatch {
  title?: string;
  description?: string;
  priceKrw?: number;
  brand?: string;
  categoryId?: string;
  fit?: Fit;
}

export const updateSellerProduct = (token: string | undefined, id: string, body: SellerProductPatch) =>
  apiRequest<SellerProductRef>(`/v1/seller/products/${encodeURIComponent(id)}`, { method: "PATCH", token, body });

/** Replaces the exposure attributes (style, season, tags...) after server schema validation. */
export const putSellerProductAttributes = (token: string | undefined, id: string, attributes: Record<string, unknown>) =>
  apiRequest<unknown>(`/v1/seller/products/${encodeURIComponent(id)}/attributes`, { method: "PUT", token, body: { attributes } });

/** Standard colour list the free colour names link to (S-08). */
export interface ColorOption { code: string; nameEn: string; nameKo: string }

export const listColorStandards = (token: string | undefined) =>
  apiRequest<ColorOption[]>("/v1/seller/products/color-standards", { token });

/** Translated title edit (S-09). The edited title wins over the machine translation. */
export interface TranslationText {
  sourceTitle: string;
  sourceDescription: string | null;
  titleEn: string | null;
  descriptionEn: string | null;
  titleEdited: boolean;
}

export const getSellerTranslations = (token: string | undefined, id: string) =>
  apiRequest<TranslationText>(`/v1/seller/products/${encodeURIComponent(id)}/translations`, { token });

export const editSellerTitleEn = (token: string | undefined, id: string, title: string) =>
  apiRequest<TranslationText>(`/v1/seller/products/${encodeURIComponent(id)}/translations/en`, { method: "PATCH", token, body: { title } });

/** Image original and translation per position (S-10). status NONE before the first translation. */
export interface ImageTranslation {
  position: number;
  url: string;
  translatedUrl: string | null;
  status: "TRANSLATED" | "UNAVAILABLE" | "NONE";
}

export const listImageTranslations = (token: string | undefined, id: string) =>
  apiRequest<ImageTranslation[]>(`/v1/seller/products/${encodeURIComponent(id)}/images`, { token });

export const retranslateImage = (token: string | undefined, id: string, position: number) =>
  apiRequest<ImageTranslation>(`/v1/seller/products/${encodeURIComponent(id)}/images/${position}/retranslate`, { method: "POST", token });

/** "번역 안 함": buyers see the original image for this position. */
export const skipImageTranslation = (token: string | undefined, id: string, position: number) =>
  apiRequest<void>(`/v1/seller/products/${encodeURIComponent(id)}/images/${position}/translation`, { method: "DELETE", token });
