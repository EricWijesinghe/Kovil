import type { ApiClient } from "./client";

export const FRAUD_ACTIONS = ["ALLOW", "REVIEW", "BLOCK"] as const;
export type FraudAction = (typeof FRAUD_ACTIONS)[number];

export const REVIEW_STATUSES = ["OPEN", "APPROVED", "BLOCKED"] as const;
export type ReviewStatus = (typeof REVIEW_STATUSES)[number];

export type ReviewDecision = "APPROVE" | "BLOCK";

/** Mirrors FraudDtos.ReviewView. Buyer ids, device and IP hashes are never sent to console. */
export interface ReviewView {
  id: string;
  assessmentId: string;
  orderId: string;
  riskScore: number;
  action: FraudAction;
  status: ReviewStatus;
  createdAt: string;
  decidedAt: string | null;
}

export interface BriefView {
  day: string;
  summary: string;
  source: "RULES" | "BEDROCK";
  createdAt: string;
}

/** Staff review queue and owner brief. The server enforces fraud:review:* and ops:brief:read. */
export const createFraudApi = (client: ApiClient) => ({
  reviews: (status?: ReviewStatus) =>
    client.get<ReviewView[]>("/v1/admin/fraud/reviews", { status }),
  decide: (id: string, decision: ReviewDecision, note?: string) =>
    client.send<ReviewView>("POST", `/v1/admin/fraud/reviews/${id}/decision`, { decision, note }),
  brief: (day?: string) => client.get<BriefView>("/v1/admin/ops/brief", { day }),
});

export type FraudApi = ReturnType<typeof createFraudApi>;
