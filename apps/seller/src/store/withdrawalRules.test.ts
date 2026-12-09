import { describe, expect, it } from "vitest";
import type { WithdrawalView } from "./storeApi";
import { canSubmitWithdrawal, withdrawalBlockers } from "./withdrawalRules";

const view = (patch: Partial<WithdrawalView> = {}): WithdrawalView => ({
  status: "ACTIVE",
  requestedAt: null,
  openOrders: 0,
  openClaims: 0,
  openSettlementHolds: 0,
  canRequest: true,
  ...patch,
});

describe("withdrawalBlockers", () => {
  it("lists only the open items that are above zero", () => {
    expect(withdrawalBlockers(view({ openClaims: 1, openSettlementHolds: 2 }))).toEqual([
      { key: "openClaims", count: 1 },
      { key: "openSettlementHolds", count: 2 },
    ]);
  });

  it("is empty when nothing is open", () => {
    expect(withdrawalBlockers(view())).toEqual([]);
  });
});

describe("canSubmitWithdrawal", () => {
  it("allows a request only while active with nothing open", () => {
    expect(canSubmitWithdrawal(view())).toBe(true);
  });

  it("blocks when an order, claim or settlement hold is open", () => {
    expect(canSubmitWithdrawal(view({ openOrders: 1, canRequest: false }))).toBe(false);
  });

  it("blocks when a request is already open", () => {
    expect(canSubmitWithdrawal(view({ status: "REQUESTED", canRequest: false }))).toBe(false);
  });
});
