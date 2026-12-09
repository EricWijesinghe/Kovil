import type { PenaltyView, WarningView } from "../api/sellerOps";

/** True while new product exposure is limited (3 cumulative warnings, 14 days). */
export const isExposureLimited = (p: Pick<PenaltyView, "exposureBlockedUntil">, now: Date): boolean =>
  p.exposureBlockedUntil !== null && new Date(p.exposureBlockedUntil).getTime() > now.getTime();

/** i18n key of a warning's reason line. */
export const warningReasonKey = (kind: WarningView["kind"]): string => `sellerNotices.warnings.kind.${kind}`;

/** Warnings are shown on the home screen only once there is at least one. */
export const hasWarnings = (p: Pick<PenaltyView, "cumulative">): boolean => p.cumulative > 0;
