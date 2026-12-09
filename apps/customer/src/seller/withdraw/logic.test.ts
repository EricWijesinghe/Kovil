import { describe, expect, it } from "vitest";
import type { WithdrawalView } from "../../api/sellerWithdrawal";
import {
  blockersOf,
  canSubmitWithdrawal,
  filedBodyKey,
  filedTitleKey,
  formatWithdrawalDate,
  runWithdrawalRequest,
} from "./logic";

const clear: WithdrawalView = {
  status: "ACTIVE",
  requestedAt: null,
  openOrders: 0,
  openClaims: 0,
  openSettlementHolds: 0,
  canRequest: true,
};

describe("blockersOf", () => {
  it("returns nothing when every count is zero", () => {
    expect(blockersOf(clear)).toEqual([]);
  });

  it("lists only the kinds that are open, in checklist order", () => {
    const view = { ...clear, openClaims: 1, openOrders: 2, canRequest: false };
    expect(blockersOf(view)).toEqual([
      { kind: "orders", count: 2 },
      { kind: "claims", count: 1 },
    ]);
  });
});

describe("canSubmitWithdrawal", () => {
  it("allows a request only when active and clear", () => {
    expect(canSubmitWithdrawal(clear)).toBe(true);
    expect(canSubmitWithdrawal({ ...clear, canRequest: false, openOrders: 1 })).toBe(false);
    expect(canSubmitWithdrawal({ ...clear, status: "REQUESTED", canRequest: false })).toBe(false);
  });
});

class ApiError extends Error {
  constructor(readonly status: number, readonly code: string) {
    super(code);
  }
}

describe("runWithdrawalRequest", () => {
  it("returns the new view on success", async () => {
    const requested = { ...clear, status: "REQUESTED" as const, canRequest: false };
    const result = await runWithdrawalRequest(async () => requested);
    expect(result).toEqual({ ok: true, view: requested });
  });

  it("maps a blocked server code to its message", async () => {
    const result = await runWithdrawalRequest(async () => {
      throw new ApiError(409, "WITHDRAWAL_BLOCKED");
    });
    expect(result).toEqual({ ok: false, errorKey: "sellerWithdraw.errors.blocked" });
  });

  it("maps a duplicate request to its message", async () => {
    const result = await runWithdrawalRequest(async () => {
      throw new ApiError(409, "WITHDRAWAL_ALREADY_REQUESTED");
    });
    expect(result).toEqual({ ok: false, errorKey: "sellerWithdraw.errors.alreadyRequested" });
  });

  it("falls back to the generic message for anything else", async () => {
    const result = await runWithdrawalRequest(async () => {
      throw new Error("network");
    });
    expect(result).toEqual({ ok: false, errorKey: "sellerWithdraw.errors.failed" });
  });
});

describe("filed state copy", () => {
  it("shows the checklist title while active, the request title while requested, completed title after processing", () => {
    expect(filedTitleKey("ACTIVE")).toBe("sellerWithdraw.checkTitle");
    expect(filedTitleKey("REQUESTED")).toBe("sellerWithdraw.requestedTitle");
    expect(filedTitleKey("COMPLETED")).toBe("sellerWithdraw.completedTitle");
  });

  it("uses the completed body only once processing is done", () => {
    expect(filedBodyKey("REQUESTED")).toBe("sellerWithdraw.requestedBody");
    expect(filedBodyKey("COMPLETED")).toBe("sellerWithdraw.completedBody");
  });

  it("never allows a second request once one is filed", () => {
    expect(canSubmitWithdrawal({ ...clear, status: "COMPLETED", canRequest: false })).toBe(false);
  });
});

describe("formatWithdrawalDate", () => {
  it("formats in the app locale, not the device locale", () => {
    const iso = "2026-12-08T00:00:00Z";
    expect(formatWithdrawalDate(iso, "en-US")).toBe(new Date(iso).toLocaleDateString("en-US"));
    expect(formatWithdrawalDate(iso, "ko")).toBe(new Date(iso).toLocaleDateString("ko"));
  });

  it("returns an empty string without a date", () => {
    expect(formatWithdrawalDate(null, "en")).toBe("");
  });
});
