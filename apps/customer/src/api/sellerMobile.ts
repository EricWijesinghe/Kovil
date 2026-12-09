import { apiRequest } from "./client";
import type { SellerOrder } from "./commerceTypes";

// Mirrors SellerProduct.variants (Variant record) on GET /v1/seller/products/{id}.
export interface SellerOption {
  id: string;
  size: string;
  color: string;
  stock: number;
}

export interface SellerProductOptions {
  id: string;
  title: string;
  status: string;
  variants: SellerOption[];
}

const enc = encodeURIComponent;

export const getSellerProductOptions = (token: string, id: string) =>
  apiRequest<SellerProductOptions>(`/v1/seller/products/${enc(id)}`, { token });

/** Per-option stock write; sold out is stock 0 (see soldOut.ts). */
export const setSellerOptionStock = (token: string | undefined, productId: string, variantId: string, stock: number) =>
  apiRequest<SellerProductOptions>(`/v1/seller/products/${enc(productId)}/stock`, {
    method: "PATCH",
    token,
    body: { variants: [{ id: variantId, stock }] },
  });

/** Takes back a tracking entry; the server refuses after the 30-minute window. */
export const undoSellerShipment = (token: string, orderId: string) =>
  apiRequest<SellerOrder>(`/v1/seller/orders/${enc(orderId)}/shipment`, { method: "DELETE", token });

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
