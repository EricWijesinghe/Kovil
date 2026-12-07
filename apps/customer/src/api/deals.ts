import { apiRequest } from "./client";

export interface DealItem {
  skuPublicId: string;
  productTitle: string;
  regularPriceKrw: number;
  dealPriceKrw: number;
  stockCap: number;
  remaining: number;
  perUserLimit: number;
}

export interface Deal {
  id: string;
  title: string;
  status: string;
  startsAt: string;
  endsAt: string;
  serverTime: string;
  items: DealItem[];
}

/** Live and upcoming time deals, stamped with server time for the countdown. */
export const listDeals = (token: string) => apiRequest<Deal[]>("/v1/deals", { token });
