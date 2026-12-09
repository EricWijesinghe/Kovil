import { apiRequest } from "../../api/client";

// Mirrors backend SellerNoticeDtos (GET /v1/seller/penalties, GET /v1/seller/notices).
export interface PenaltyEntry {
  kind: "SOLD_OUT_WARNING" | "EXPOSURE_BLOCK";
  createdAt: string;
  expiresAt: string | null;
}

export interface PenaltyStatus {
  warningsSinceBlock: number;
  warningLimit: number;
  exposureBlockedUntil: string | null;
  history: PenaltyEntry[];
}

export interface NoticeView {
  id: string;
  kind: "COMMISSION_CHANGE";
  ratePercent: number;
  effectiveAt: string;
  createdAt: string;
}

export const getPenaltyStatus = (token: string) => apiRequest<PenaltyStatus>("/v1/seller/penalties", { token });

export const listSellerNotices = (token: string) => apiRequest<NoticeView[]>("/v1/seller/notices", { token });
