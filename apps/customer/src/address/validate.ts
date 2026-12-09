import type { AddressRequest } from "../api/address";
import { isE164, isKrMobile } from "./phone";

export type AddressField = "recipient" | "phone" | "postalCode" | "roadAddressKo" | "detail";

/** Detail is dong/ho digits only: any Latin letter is rejected before ordering. */
export const hasLatin = (text: string): boolean => /[A-Za-z]/.test(text);

/** Mirrors the server rules in address.yaml. English names pass; phone is a Korean mobile or an E.164 number. */
export function firstAddressError(draft: AddressRequest): AddressField | null {
  if (!draft.recipient.trim() || draft.recipient.length > 100) return "recipient";
  if (!isKrMobile(draft.phone) && !isE164(draft.phone)) return "phone";
  if (!/^[0-9]{5}$/.test(draft.postalCode.trim())) return "postalCode";
  if (!draft.roadAddressKo?.trim() || draft.roadAddressKo.length > 300) return "roadAddressKo";
  if (!draft.detail.trim() || draft.detail.length > 200 || hasLatin(draft.detail)) return "detail";
  return null;
}

/** Normalises the phone to digits (and leading +) so the server pattern always matches. */
export function toAddressRequest(draft: AddressRequest): AddressRequest {
  return {
    ...draft,
    recipient: draft.recipient.trim(),
    phone: draft.phone.replace(/[\s-]/g, ""),
    postalCode: draft.postalCode.trim(),
    countryCode: "KR",
    roadAddressKo: draft.roadAddressKo?.trim(),
    detail: draft.detail.trim(),
  };
}
