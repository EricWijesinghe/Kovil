import type { WithdrawalView } from "../../api/sellerWithdrawal";

export type BlockerKind = "orders" | "claims" | "settlementHolds";

export interface Blocker {
  readonly kind: BlockerKind;
  readonly count: number;
}

/** Open items that stop a leave request, in the order the checklist shows them. Empty when clear. */
export function blockersOf(view: WithdrawalView): readonly Blocker[] {
  const all: Blocker[] = [
    { kind: "orders", count: view.openOrders },
    { kind: "claims", count: view.openClaims },
    { kind: "settlementHolds", count: view.openSettlementHolds },
  ];
  return all.filter((b) => b.count > 0);
}

/** The request button is live only when nothing is open and no request is pending. */
export function canSubmitWithdrawal(view: WithdrawalView): boolean {
  return view.status === "ACTIVE" && view.canRequest;
}

export type WithdrawalActionResult = { ok: true; view: WithdrawalView } | { ok: false; errorKey: string };

const ERROR_KEYS: Readonly<Record<string, string>> = {
  WITHDRAWAL_BLOCKED: "sellerWithdraw.errors.blocked",
  WITHDRAWAL_ALREADY_REQUESTED: "sellerWithdraw.errors.alreadyRequested",
};

/** The RFC 9457 `code` on an ApiError; duck-typed so this module stays free of the client's env reads. */
function errorCode(error: unknown): string {
  if (typeof error === "object" && error !== null && "code" in error && typeof error.code === "string") return error.code;
  return "";
}

/** Runs the request once and maps a known server code to an i18n key; anything else is generic. */
export async function runWithdrawalRequest(send: () => Promise<WithdrawalView>): Promise<WithdrawalActionResult> {
  try {
    return { ok: true, view: await send() };
  } catch (error) {
    const code = errorCode(error);
    return { ok: false, errorKey: ERROR_KEYS[code] ?? "sellerWithdraw.errors.failed" };
  }
}

/** Title key for the withdrawal card: the checklist while active, the filed state otherwise. */
export function filedTitleKey(status: WithdrawalView["status"]): string {
  if (status === "COMPLETED") return "sellerWithdraw.completedTitle";
  return status === "REQUESTED" ? "sellerWithdraw.requestedTitle" : "sellerWithdraw.checkTitle";
}

export function filedBodyKey(status: WithdrawalView["status"]): string {
  return status === "COMPLETED" ? "sellerWithdraw.completedBody" : "sellerWithdraw.requestedBody";
}

/** Date in the app's chosen locale, not the device locale. */
export function formatWithdrawalDate(iso: string | null, locale: string): string {
  return iso ? new Date(iso).toLocaleDateString(locale) : "";
}
