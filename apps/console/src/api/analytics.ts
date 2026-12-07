import type { ApiClient } from "./client";

export interface FunnelStep {
  eventType: "PRODUCT_VIEW" | "ADD_TO_CART" | "CHECKOUT_START" | "PURCHASE";
  events: number;
  sessions: number;
}

export interface OpsDay {
  day: string;
  placed: number;
  paid: number;
  cancelled: number;
  paidGmvKrw: number;
}

export interface FunnelReport {
  from: string;
  to: string;
  steps: FunnelStep[];
  ops: OpsDay[];
}

/** Read-only; the server enforces analytics:read. */
export const createAnalyticsApi = (client: ApiClient) => ({
  funnel: (from?: string, to?: string) =>
    client.get<FunnelReport>("/v1/admin/analytics/funnel", { from, to }),
});

export type AnalyticsApi = ReturnType<typeof createAnalyticsApi>;
