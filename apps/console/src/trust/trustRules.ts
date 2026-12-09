import { atLeast, type Role } from "../auth/policy";
import type { MediaItem, MediaStatus } from "../api/media";
import type { ReportStatus, ReportView, SanctionKind, SanctionView, TakedownStatus, TrustReason } from "../api/trust";

/** UX gate only; the server enforces support:pii:reveal and trust:* permissions. */
export const canRevealPii = (role: Role): boolean => atLeast(role, "ADMIN");

/** Free-text decisions and reveals must carry a non-blank reason (audit trail). */
export const hasText = (value: string): boolean => value.trim().length > 0;

export const canDecideReport = (status: ReportStatus): boolean => status === "OPEN";

/** Product removal needs a coded reason (what the seller sees) and a note (audit trail). */
export const canRemoveProduct = (takedownReason: string, note: string): boolean =>
  takedownReason !== "" && hasText(note);

export interface ProductReportGroup {
  targetPublicId: string;
  reportIds: string[];
  firstReportedAt: string;
  reasons: TrustReason[];
}

/** Open product reports grouped per product: count, first report date and distinct reasons. */
export function groupOpenProductReports(reports: ReportView[]): ProductReportGroup[] {
  const groups = new Map<string, ProductReportGroup>();
  for (const r of reports) {
    if (r.subjectType !== "PRODUCT" || r.status !== "OPEN") continue;
    const g = groups.get(r.targetPublicId);
    if (g === undefined) {
      groups.set(r.targetPublicId, { targetPublicId: r.targetPublicId, reportIds: [r.id], firstReportedAt: r.createdAt, reasons: [r.reason] });
      continue;
    }
    groups.set(r.targetPublicId, {
      ...g,
      reportIds: [...g.reportIds, r.id],
      firstReportedAt: r.createdAt < g.firstReportedAt ? r.createdAt : g.firstReportedAt,
      reasons: g.reasons.includes(r.reason) ? g.reasons : [...g.reasons, r.reason],
    });
  }
  return [...groups.values()].sort((a, b) => a.firstReportedAt.localeCompare(b.firstReportedAt));
}

/** Product reports remove the listing; user reports suspend the account (server enforces the sanction kind per subject). */
export const actionKindFor = (subjectType: ReportView["subjectType"]): SanctionKind =>
  subjectType === "PRODUCT" ? "LISTING_REMOVAL" : "ACCOUNT_SUSPENSION";

export const canDecideMedia = (status: MediaStatus): boolean => status === "PENDING";

/** Approval needs served variants and every one must be EXIF-stripped. */
export const canApproveMedia = (item: MediaItem): boolean =>
  canDecideMedia(item.status) && item.variants.length > 0 && item.variants.every((v) => v.exifStripped);

export type TakedownAction = "reject" | "remove" | "restore";

/** Server state machine: RECEIVED can be rejected or removed; REMOVED/COUNTER_NOTICED can be restored (server may 409 before the window ends). */
export const takedownActions = (status: TakedownStatus): TakedownAction[] => {
  if (status === "RECEIVED") return ["reject", "remove"];
  return status === "REMOVED" || status === "COUNTER_NOTICED" ? ["restore"] : [];
};

export const canAppeal = (s: SanctionView): boolean => s.status === "ACTIVE";

/** A sanction is expired once its end time has passed; null expiresAt means permanent. */
export const isSanctionExpired = (s: SanctionView, now: number): boolean =>
  s.expiresAt !== null && Date.parse(s.expiresAt) <= now;

/** Returns an i18n key for the first failing rule, or null when the draft is valid. */
export function sanctionDraftError(draft: { reason: string; expiresAt: string | null }, now: number): string | null {
  if (!hasText(draft.reason)) return "trust.err.reasonRequired";
  if (draft.expiresAt === null) return null;
  const at = Date.parse(draft.expiresAt);
  if (Number.isNaN(at)) return "trust.err.dateInvalid";
  return at > now ? null : "trust.err.dateInPast";
}

const DAY_MS = 86_400_000;

/** ISO deadline `days` after `now`. */
export const expiryFromDays = (days: number, now: number): string => new Date(now + days * DAY_MS).toISOString();
