import type { ApiClient } from "./client";

export const REPORT_STATUSES = ["OPEN", "ACTIONED", "DISMISSED"] as const;
export type ReportStatus = (typeof REPORT_STATUSES)[number];

/** Contract: POST /v1/admin/trust/reports/{id}/decision. Body is pending (see docs/openapi-pending/console-wire.yaml). */
export const REPORT_DECISIONS = ["DISMISS", "SANCTION"] as const;
export type ReportDecision = (typeof REPORT_DECISIONS)[number];

export const SANCTION_TYPES = ["WARNING", "SUSPEND", "BAN"] as const;
export type SanctionType = (typeof SANCTION_TYPES)[number];

export const SANCTION_STATUSES = ["ACTIVE", "EXPIRED", "APPEALED", "REVERSED"] as const;
export type SanctionStatus = (typeof SANCTION_STATUSES)[number];

export const TAKEDOWN_STATUSES = ["RECEIVED", "REMOVED", "COUNTER_NOTICED", "RESTORED", "REJECTED"] as const;
export type TakedownStatus = (typeof TAKEDOWN_STATUSES)[number];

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

/** Takedown notice. Shape is not yet in openapi (pending); fields are what the queue screen renders. */
export interface TakedownView {
  id: string;
  listingId: string;
  status: TakedownStatus;
  receivedAt: string;
}

export interface CreateSanctionBody {
  userId: string;
  type: SanctionType;
  reason: string;
  expiresAt: string | null;
}

/** Trust & safety queue. The server enforces trust:report:*, trust:sanction:* and takedown permissions. */
export const createTrustApi = (client: ApiClient) => ({
  /** Open reports only, oldest first (contract has no status filter). */
  reports: () => client.get<ReportView[]>("/v1/admin/trust/reports"),
  decideReport: (id: string, decision: ReportDecision, note: string) =>
    client.send<ReportView>("POST", `/v1/admin/trust/reports/${id}/decision`, { decision, note }),
  /** Not yet in openapi (pending). */
  sanctions: (status?: SanctionStatus) => client.get<SanctionView[]>("/v1/admin/trust/sanctions", { status }),
  issueSanction: (body: CreateSanctionBody) => client.send<SanctionView>("POST", "/v1/admin/trust/sanctions", body),
  liftSanction: (id: string) => client.send<SanctionView>("POST", `/v1/admin/trust/sanctions/${id}/lift`),
  decideAppeal: (id: string, decision: AppealDecision, note: string) =>
    client.send<SanctionView>("POST", `/v1/admin/trust/sanctions/${id}/appeal-decision`, { decision, note }),
  takedowns: (status?: TakedownStatus) => client.get<TakedownView[]>("/v1/admin/trust/takedowns", { status }),
  rejectTakedown: (id: string) => client.send<TakedownView>("POST", `/v1/admin/trust/takedowns/${id}/reject`),
  removeTakedown: (id: string) => client.send<TakedownView>("POST", `/v1/admin/trust/takedowns/${id}/remove`),
  restoreTakedown: (id: string) => client.send<TakedownView>("POST", `/v1/admin/trust/takedowns/${id}/restore`),
});

export type TrustApi = ReturnType<typeof createTrustApi>;
