import type { ApiClient } from "./client";

export const REPORT_STATUSES = ["OPEN", "ACTIONED", "DISMISSED"] as const;
export type ReportStatus = (typeof REPORT_STATUSES)[number];

export const REPORT_DECISIONS = ["DISMISS", "TAKEDOWN", "SANCTION"] as const;
export type ReportDecision = (typeof REPORT_DECISIONS)[number];

export const SANCTION_TYPES = ["WARNING", "SUSPEND", "BAN"] as const;
export type SanctionType = (typeof SANCTION_TYPES)[number];

export const SANCTION_STATUSES = ["ACTIVE", "EXPIRED", "APPEALED", "REVERSED"] as const;
export type SanctionStatus = (typeof SANCTION_STATUSES)[number];

export type AppealDecision = "UPHOLD" | "REVERSE";

/** Mirrors TrustDtos.ReportView. Reporter identity is never sent to console. */
export interface ReportView {
  id: string;
  targetType: "LISTING" | "REVIEW" | "USER";
  targetId: string;
  reason: string;
  status: ReportStatus;
  createdAt: string;
  decidedAt: string | null;
}

/** Mirrors TrustDtos.SanctionView. `expiresAt` null means permanent. */
export interface SanctionView {
  id: string;
  userId: string;
  type: SanctionType;
  status: SanctionStatus;
  reason: string;
  issuedAt: string;
  expiresAt: string | null;
  appealNote: string | null;
}

export interface CreateSanctionBody {
  userId: string;
  type: SanctionType;
  reason: string;
  expiresAt: string | null;
}

/** Trust & safety queue. The server enforces trust:report:* and trust:sanction:* permissions. */
export const createTrustApi = (client: ApiClient) => ({
  reports: (status?: ReportStatus) => client.get<ReportView[]>("/v1/admin/trust/reports", { status }),
  decideReport: (id: string, decision: ReportDecision, note: string) =>
    client.send<ReportView>("POST", `/v1/admin/trust/reports/${id}/decision`, { decision, note }),
  sanctions: (status?: SanctionStatus) => client.get<SanctionView[]>("/v1/admin/trust/sanctions", { status }),
  issueSanction: (body: CreateSanctionBody) => client.send<SanctionView>("POST", "/v1/admin/trust/sanctions", body),
  decideAppeal: (id: string, decision: AppealDecision, note: string) =>
    client.send<SanctionView>("POST", `/v1/admin/trust/sanctions/${id}/appeal-decision`, { decision, note }),
});

export type TrustApi = ReturnType<typeof createTrustApi>;
