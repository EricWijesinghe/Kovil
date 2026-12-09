import type { AddressCandidate, AddressRequest } from "../api/address";

export type SearchLang = "KO" | "EN";

/** Korean UI searches Korean road names first; any other UI starts in English. */
export function defaultSearchLang(locale: string): SearchLang {
  return locale === "ko" ? "KO" : "EN";
}

/**
 * Fills the draft from a picked juso result. A Korean result sets the Korean road; an English
 * result sets the English road. juso's English API has no Korean twin, so an English pick still
 * needs the Korean road typed or searched (KR delivery requires it).
 */
export function applyCandidate(draft: AddressRequest, lang: SearchLang, c: AddressCandidate): AddressRequest {
  const road = c.roadAddress ?? "";
  return {
    ...draft,
    postalCode: c.zipCode ?? "",
    ...(lang === "EN" ? { roadAddressEn: road } : { roadAddressKo: road }),
  };
}
