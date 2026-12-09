import { SellerApiError } from "./apiError";
import type { ReturnStatus, SellerReturn } from "./returnsApi";

const OPEN: readonly ReturnStatus[] = ["REQUESTED", "APPROVED", "PICKUP_SCHEDULED", "RECEIVED"];
const TRACKING_PATTERN = /^[A-Za-z0-9-]{4,40}$/;
const REJECT_REASON_MAX = 500;

const newest = (rows: readonly SellerReturn[]): SellerReturn | undefined =>
  rows.reduce<SellerReturn | undefined>((best, row) => (best === undefined || row.requestedAt > best.requestedAt ? row : best), undefined);

/** The claim a chat thread is about: newest open claim on the thread's order, else newest claim on it. */
export function pickClaim(returns: readonly SellerReturn[], orderId: string | null): SellerReturn | undefined {
  if (orderId === null) return undefined;
  const mine = returns.filter((row) => row.orderId === orderId);
  return newest(mine.filter((row) => OPEN.includes(row.status))) ?? newest(mine);
}

export const canApprove = (status: ReturnStatus): boolean => status === "REQUESTED";
export const canReject = (status: ReturnStatus): boolean => status === "REQUESTED";
export const canSchedulePickup = (status: ReturnStatus): boolean => status === "APPROVED";
export const canConfirmArrival = (status: ReturnStatus): boolean => status === "PICKUP_SCHEDULED";
export const canInspect = (status: ReturnStatus): boolean => status === "RECEIVED";

export const isValidTrackingNo = (value: string): boolean => TRACKING_PATTERN.test(value.trim());

/** The server requires a non-blank reason of at most 500 characters. */
export const isValidRejectReason = (value: string): boolean => {
  const length = value.trim().length;
  return length > 0 && length <= REJECT_REASON_MAX;
};

/** 409 is the server's illegal-transition answer (another tab or staff already moved the claim). */
export function actionErrorKey(error: unknown): "claim.error.conflict" | "claim.error.generic" {
  return error instanceof SellerApiError && error.status === 409 ? "claim.error.conflict" : "claim.error.generic";
}

const SEOUL_FORMAT = new Intl.DateTimeFormat("ko-KR", {
  timeZone: "Asia/Seoul",
  month: "numeric",
  day: "numeric",
  hour: "2-digit",
  minute: "2-digit",
  hour12: false,
});

/** Seoul wall-clock time for claim deadlines, e.g. "12. 4. 12:00". */
export function formatDeadline(iso: string | null): string {
  if (iso === null) return "";
  return SEOUL_FORMAT.format(new Date(iso));
}
