import type { ApiClient } from "./client";

// Contract: docs/openapi-pending/time-deals.yaml. Routes are live once that fragment merges.
export interface DealItemView {
  skuPublicId: string;
  productTitle: string;
  regularPriceKrw: number;
  dealPriceKrw: number;
  stockCap: number;
  remaining: number;
  perUserLimit: number;
}

export interface DealView {
  id: string;
  title: string;
  status: string;
  startsAt: string;
  endsAt: string;
  serverTime: string;
  items: DealItemView[];
}

export interface CreateDealRequest {
  title: string;
  startsAt: string;
  endsAt: string;
}

export interface AddDealItemRequest {
  skuPublicId: string;
  dealPriceKrw: number;
  stockCap: number;
  perUserLimit: number;
}

export const createDealsAdminApi = (api: ApiClient) => ({
  list: () => api.get<DealView[]>("/v1/admin/deals"),
  create: (body: CreateDealRequest) => api.send<{ id: string }>("POST", "/v1/admin/deals", body),
  addItem: (id: string, body: AddDealItemRequest) =>
    api.send<void>("POST", `/v1/admin/deals/${encodeURIComponent(id)}/items`, body),
  cancel: (id: string) => api.send<void>("POST", `/v1/admin/deals/${encodeURIComponent(id)}/cancel`),
});

export type DealsAdminApi = ReturnType<typeof createDealsAdminApi>;
