import type { ApiClient } from "./client";
import { toApiError } from "./client";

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

export interface NationalityShare {
  code: string;
  signups: number;
  share: number;
  highlighted: boolean;
}

export interface NationalityReport {
  from: string;
  to: string;
  totalDeclared: number;
  nationalities: NationalityShare[];
}

export interface ReviewUploadResult {
  locale: string;
  accepted: number;
  skipped: number;
}

/** Read-only; the server enforces analytics:read. */
export const createAnalyticsApi = (client: ApiClient) => ({
  funnel: (from?: string, to?: string) =>
    client.get<FunnelReport>("/v1/admin/analytics/funnel", { from, to }),
  nationality: (from?: string, to?: string) =>
    client.get<NationalityReport>("/v1/admin/analytics/nationality", { from, to }),
});

export type AnalyticsApi = ReturnType<typeof createAnalyticsApi>;

/** CSV bodies are text, not JSON, so these bypass the JSON client. Cookie session, as the client does. */
export const createReviewCsvApi = (apiBase: string, fetchFn: typeof fetch = fetch) => {
  const reviewPath = (suffix: string, locale: string) =>
    `${apiBase}/v1/admin/analytics/translation-review/${suffix}?locale=${encodeURIComponent(locale)}`;
  return {
    exportUrl: (locale: string) => reviewPath("export", locale),
    exportCsv: async (locale: string): Promise<string> => {
      const res = await fetchFn(reviewPath("export", locale), { credentials: "include", headers: { Accept: "text/csv" } });
      if (!res.ok) throw await toApiError(res);
      return res.text();
    },
    upload: async (locale: string, csv: string): Promise<ReviewUploadResult> => {
      const res = await fetchFn(reviewPath("upload", locale), {
        method: "POST",
        credentials: "include",
        headers: { "Content-Type": "text/csv", Accept: "application/json" },
        body: csv,
      });
      if (!res.ok) throw await toApiError(res);
      return (await res.json()) as ReviewUploadResult;
    },
  };
};
