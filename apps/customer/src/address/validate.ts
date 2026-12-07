import type { AddressRequest } from "../api/address";

export type AddressField = "recipient" | "phone" | "postalCode" | "roadAddressKo" | "detail";

/** Mirrors the server rules in address.yaml. Returns the first failing field, or null when the draft is sendable. */
export function firstAddressError(draft: AddressRequest): AddressField | null {
  if (!draft.recipient.trim() || draft.recipient.length > 100) return "recipient";
  if (!/^\+?[0-9]{8,15}$/.test(draft.phone.replace(/[\s-]/g, ""))) return "phone";
  if (!/^[0-9]{5}$/.test(draft.postalCode.trim())) return "postalCode";
  if (!draft.roadAddressKo?.trim() || draft.roadAddressKo.length > 300) return "roadAddressKo";
  if (!draft.detail.trim() || draft.detail.length > 200) return "detail";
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
