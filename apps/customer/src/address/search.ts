import type { AddressCandidate, AddressRequest } from "../api/address";

export type SearchLang = "KO" | "EN";

/** Korean UI searches Korean road names first; any other UI starts in English. */
export function defaultSearchLang(locale: string): SearchLang {
  return locale === "ko" ? "KO" : "EN";
}

/**
 * The Korean candidate for the same place as an English pick: same postal code and legal-dong code.
 * juso's English API has no Korean road, so the Korean search (by postal code) supplies it.
 */
export function koreanTwin(
  picked: AddressCandidate,
  korean: readonly AddressCandidate[],
): AddressCandidate | undefined {
  if (!picked.zipCode || !picked.admCode) return undefined;
  return korean.find((k) => !!k.roadAddress && k.zipCode === picked.zipCode && k.admCode === picked.admCode);
}

/**
 * Fills the draft from a picked juso result. A Korean result sets the Korean road. An English result
 * sets the English road and, when its Korean twin is known, the Korean road too (Korea delivery needs it).
 */
export function applyCandidate(
  draft: AddressRequest,
  lang: SearchLang,
  c: AddressCandidate,
  twin?: AddressCandidate,
): AddressRequest {
  const road = c.roadAddress ?? "";
  const base = { ...draft, postalCode: c.zipCode ?? "" };
  if (lang === "KO") return { ...base, roadAddressKo: road };
  return { ...base, roadAddressEn: road, ...(twin?.roadAddress ? { roadAddressKo: twin.roadAddress } : {}) };
}
