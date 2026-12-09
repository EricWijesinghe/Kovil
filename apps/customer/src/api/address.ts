import { apiRequest } from "./client";

/** Mirrors docs/openapi-pending/address.yaml (AddressRequest / Address / AddressCandidate). */
export interface AddressRequest {
  recipient: string;
  phone: string;
  countryCode: string;
  postalCode: string;
  roadAddressKo?: string | undefined;
  roadAddressEn?: string;
  detail: string;
  isDefault?: boolean;
}

export interface Address extends AddressRequest {
  id: string;
}

export interface AddressCandidate {
  roadAddress?: string;
  jibunAddress?: string;
  zipCode?: string;
  admCode?: string;
}

export const searchAddress = (token: string, q: string, lang: "KO" | "EN" = "KO") =>
  apiRequest<AddressCandidate[]>(`/v1/address/search?q=${encodeURIComponent(q)}&lang=${lang}&size=10`, { token });

export const listMyAddresses = (token: string) => apiRequest<Address[]>("/v1/me/addresses", { token });

export const createMyAddress = (token: string, body: AddressRequest) =>
  apiRequest<Address>("/v1/me/addresses", { method: "POST", token, body });

export const updateMyAddress = (token: string, id: string, body: AddressRequest) =>
  apiRequest<Address>(`/v1/me/addresses/${encodeURIComponent(id)}`, { method: "PUT", token, body });

export const deleteMyAddress = (token: string, id: string) =>
  apiRequest<void>(`/v1/me/addresses/${encodeURIComponent(id)}`, { method: "DELETE", token });
