import { apiRequest } from "./client";

const enc = encodeURIComponent;

/** Direct price edit from the product list (S-15). 409 PRICE_LOCKED while a period discount is open. */
export const setSellerPrice = async (token: string | undefined, productId: string, priceKrw: number): Promise<void> => {
  await apiRequest(`/v1/seller/products/${enc(productId)}/price`, { method: "PATCH", token, body: { priceKrw } });
};

/** Stops selling without touching stock (LIVE to PAUSED). */
export const stopSellerSale = async (token: string | undefined, productId: string): Promise<void> => {
  await apiRequest(`/v1/seller/products/${enc(productId)}/stop-sale`, { method: "POST", token });
};

/** Resumes a paused product (PAUSED to LIVE). */
export const resumeSellerSale = async (token: string | undefined, productId: string): Promise<void> => {
  await apiRequest(`/v1/seller/products/${enc(productId)}/resume-sale`, { method: "POST", token });
};
