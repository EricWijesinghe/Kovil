import { apiRequest } from "./client";

// Shapes follow the F15-03 pending OpenAPI fragment (docs/openapi-pending/F15-03.yaml).
export type PointsTier = "BRONZE" | "SILVER" | "GOLD";
/** Every kind the backend writes to points_journal (LoyaltyLedger). */
export type PointsKind =
  | "EARN_PURCHASE" | "EARN_CHECKIN" | "EARN_REFERRAL" | "EARN_PRICE_PROTECTION"
  | "EARN_REVIEW" | "EARN_OOTD" | "EARN_COMMENT" | "SPEND_CHECKOUT" | "EXPIRE"
  | "REVERSE_EARN" | "RESTORE_SPEND";

export interface PointsBalance {
  balance: number;
  tier: PointsTier;
  earnRateBp: number;
  maxSpendBp: number;
  checkedInToday: boolean;
  /** Points whose lot lapses within 30 days (C-68). */
  expiringWithin30Days: number;
  /** First lapse date among those points; null when none. */
  expiringFirstAt?: string | null;
}

export interface PointsHistoryItem {
  id: string;
  kind: PointsKind;
  points: number;
  createdAt: string;
}

export interface PointsCheckin {
  date: string;
  pointsEarned: number;
  balance: number;
}

export const getPointsBalance = (token: string) =>
  apiRequest<PointsBalance>("/v1/points/balance", { token });

/** Earn amounts and reclaim window shown next to community actions (C-64, C-66). */
export interface PointsPolicy { ootdPoints: number; commentPoints: number; reclaimWindowDays: number }
export const getPointsPolicy = (token: string) =>
  apiRequest<PointsPolicy>("/v1/points/policy", { token });

export const listPointsHistory = (token: string, limit = 20) =>
  apiRequest<PointsHistoryItem[]>(`/v1/points/history?limit=${limit}`, { token });

/** One claim per KST day; a second claim returns 409 CHECKIN_ALREADY_DONE. */
export const checkInForPoints = (token: string) =>
  apiRequest<PointsCheckin>("/v1/points/check-ins", { method: "POST", token });
