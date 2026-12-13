import { sellerRequest } from "../api";
import type { SellerSession } from "../session";
import type { ImageTranslation, TranslationView } from "./translationRules";

/** English is the only translation target in the MVP (openapi lang enum). */
export const TARGET_LANG = "en";

const base = (id: string) => `/v1/seller/products/${encodeURIComponent(id)}`;

export function getTranslation(session: SellerSession, id: string): Promise<TranslationView> {
  return sellerRequest<TranslationView>(session, `${base(id)}/translations/${TARGET_LANG}`);
}

/** A blank title reverts to the machine text (server rule). */
export function patchTranslationTitle(session: SellerSession, id: string, title: string): Promise<TranslationView> {
  return sellerRequest<TranslationView>(session, `${base(id)}/translations/${TARGET_LANG}`, { method: "PATCH", body: { title } });
}

export function listImageTranslations(session: SellerSession, id: string): Promise<readonly ImageTranslation[]> {
  return sellerRequest<readonly ImageTranslation[]>(session, `${base(id)}/image-translations/${TARGET_LANG}`);
}

export function retranslateImage(session: SellerSession, id: string, imageId: number): Promise<ImageTranslation> {
  return sellerRequest<ImageTranslation>(session, `${base(id)}/image-translations/${TARGET_LANG}/${imageId}/retranslate`, { method: "POST" });
}

export function skipImageTranslation(session: SellerSession, id: string, imageId: number): Promise<ImageTranslation> {
  return sellerRequest<ImageTranslation>(session, `${base(id)}/image-translations/${TARGET_LANG}/${imageId}/skip`, { method: "POST" });
}
