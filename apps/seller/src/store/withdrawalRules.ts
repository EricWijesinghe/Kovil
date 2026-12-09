import type { WithdrawalView } from "./storeApi";

export type WithdrawalBlocker = "openOrders" | "openClaims" | "openSettlementHolds";

/** The open items that block 탈점. Empty means nothing is in the way. */
export function withdrawalBlockers(view: WithdrawalView): readonly { readonly key: WithdrawalBlocker; readonly count: number }[] {
  return (
    [
      { key: "openOrders", count: view.openOrders },
      { key: "openClaims", count: view.openClaims },
      { key: "openSettlementHolds", count: view.openSettlementHolds },
    ] as const
  ).filter((b) => b.count > 0);
}

/** Submit only when the server says nothing blocks it and no request is already open. */
export const canSubmitWithdrawal = (view: WithdrawalView): boolean => view.status === "ACTIVE" && view.canRequest && withdrawalBlockers(view).length === 0;
