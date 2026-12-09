import type { ApiClient } from "./client";

export const REPORT_STATUSES = ["OPEN", "ACTIONED", "DISMISSED"] as const;
export type ReportStatus = (typeof REPORT_STATUSES)[number];

/** Mirrors TrustDtos.ReportDecision. ACTION issues the sanction named by `kind` and closes the report. */
export const REPORT_DECISIONS = ["DISMISS", "ACTION"] as const;
export type ReportDecision = (typeof REPORT_DECISIONS)[number];

/** Mirrors TrustDtos.SanctionKind. */
export const SANCTION_KINDS = ["WARN", "LISTING_REMOVAL", "SELLING_SUSPENSION", "ACCOUNT_SUSPENSION", "POSTING_RESTRICTION"] as const;
/** Kinds that target a user (PRODUCT subjects take WARN or LISTING_REMOVAL). */
export const USER_SANCTION_KINDS = ["WARN", "SELLING_SUSPENSION", "ACCOUNT_SUSPENSION", "POSTING_RESTRICTION"] as const satisfies readonly SanctionKind[];
export type SanctionKind = (typeof SANCTION_KINDS)[number];

export const TRUST_REASONS = ["COUNTERFEIT", "PROHIBITED", "FRAUD", "HARASSMENT", "OTHER"] as const;
export type TrustReason = (typeof TRUST_REASONS)[number];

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
  subjectType: "PRODUCT" | "USER";
  targetPublicId: string;
  reason: TrustReason;
  status: ReportStatus;
  createdAt: string;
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

/** `kind` and `reason` are required for ACTION; DISMISS sends only the decision. */
export interface ReportDecisionBody {
  decision: ReportDecision;
  kind?: SanctionKind;
  reason?: string;
}

/** Mirrors TrustDtos.SanctionRequest. The server rejects `type`; a USER subject takes a user kind. */
export interface CreateSanctionBody {
  subjectType: "USER";
  targetPublicId: string;
  kind: (typeof USER_SANCTION_KINDS)[number];
  reason: string;
  expiresAt: string | null;
}

/** Trust & safety queue. The server enforces trust:report:*, trust:sanction:* and takedown permissions. */
export const createTrustApi = (client: ApiClient) => ({
  /** Open reports only, oldest first (contract has no status filter). */
  reports: () => client.get<ReportView[]>("/v1/admin/trust/reports"),
  decideReport: (id: string, body: ReportDecisionBody) =>
    client.send<ReportView>("POST", `/v1/admin/trust/reports/${id}/decision`, body),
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
