import { apiRequest } from "./client";

/** Mirrors SettlementDtos.FeeNoticeView. categorySlug is null when the change covers all categories. */
export interface FeeNotice {
  id: string;
  categorySlug: string | null;
  rateBp: number;
  effectiveFrom: string;
}

export const getFeeNotices = (token: string) => apiRequest<FeeNotice[]>("/v1/seller/notices/fee-changes", { token });
