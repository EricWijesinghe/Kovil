import type { Address, AddressRequest } from "../api/address";

/** Form draft for an existing address: every saved field, default flag kept as it is. */
export function draftFrom(a: Address): AddressRequest {
  return {
    recipient: a.recipient,
    phone: a.phone,
    countryCode: a.countryCode,
    postalCode: a.postalCode,
    roadAddressKo: a.roadAddressKo ?? "",
    ...(a.roadAddressEn === undefined ? {} : { roadAddressEn: a.roadAddressEn }),
    detail: a.detail,
    isDefault: a.isDefault === true,
  };
}

/** PUT body that changes only the default flag; PUT replaces the whole record, so every field is sent. */
export function defaultRequest(a: Address): AddressRequest {
  return { ...draftFrom(a), isDefault: true };
}

/** Saved list with exactly one default: the given id, everything else cleared. Returns new objects. */
export function withDefault(list: readonly Address[], id: string): Address[] {
  return list.map((a) => ({ ...a, isDefault: a.id === id }));
}

/** Checkout preselection: the current choice if still saved, else the default, else the first entry. */
export function preferredAddress(list: readonly Address[], selectedId?: string): Address | undefined {
  return list.find((a) => a.id === selectedId) ?? list.find((a) => a.isDefault) ?? list[0];
}
