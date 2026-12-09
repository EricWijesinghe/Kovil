import { describe, expect, it } from "vitest";
import { SellerApiError } from "./apiError";
import { actionErrorKey, formatDeadline, isValidRejectReason, isValidTrackingNo, pickClaim } from "./claimRules";
import type { ReturnStatus, SellerReturn } from "./returnsApi";

const claim = (id: string, orderId: string, status: ReturnStatus, requestedAt: string): SellerReturn => ({
  id,
  orderId,
  sellerOrderId: "so",
  kind: "RETURN",
  reasonCode: "SIZE_MISMATCH",
  qty: 1,
  status,
  refundAmountKrw: null,
  replacementLineId: null,
  pickupCarrier: null,
  pickupTrackingNo: null,
  requestedAt,
  sellerId: 1,
  rejectReason: null,
  helpRequestedAt: null,
  helpEscalationDueAt: null,
});

describe("pickClaim", () => {
  it("prefers the newest open claim on the order", () => {
    const rows = [
      claim("old-done", "o1", "COMPLETED", "2026-12-01T00:00:00Z"),
      claim("open-a", "o1", "REQUESTED", "2026-12-02T00:00:00Z"),
      claim("open-b", "o1", "APPROVED", "2026-12-03T00:00:00Z"),
      claim("other", "o2", "REQUESTED", "2026-12-09T00:00:00Z"),
    ];

    expect(pickClaim(rows, "o1")?.id).toBe("open-b");
  });

  it("falls back to the newest closed claim when none is open", () => {
    const rows = [claim("a", "o1", "REJECTED", "2026-12-01T00:00:00Z"), claim("b", "o1", "COMPLETED", "2026-12-05T00:00:00Z")];

    expect(pickClaim(rows, "o1")?.id).toBe("b");
  });

  it("returns undefined for threads without an order or without claims", () => {
    expect(pickClaim([claim("a", "o1", "REQUESTED", "2026-12-01T00:00:00Z")], null)).toBeUndefined();
    expect(pickClaim([claim("a", "o1", "REQUESTED", "2026-12-01T00:00:00Z")], "o9")).toBeUndefined();
  });
});

describe("validation", () => {
  it("requires a non-blank reject reason up to 500 characters", () => {
    expect(isValidRejectReason("   ")).toBe(false);
    expect(isValidRejectReason("사이즈 확인 필요")).toBe(true);
    expect(isValidRejectReason("a".repeat(501))).toBe(false);
  });

  it("matches the server tracking-number pattern after trimming", () => {
    expect(isValidTrackingNo(" 6893-1204 ")).toBe(true);
    expect(isValidTrackingNo("abc")).toBe(false);
    expect(isValidTrackingNo("bad/number")).toBe(false);
  });
});

describe("actionErrorKey", () => {
  it("maps 409 to the conflict message and anything else to generic", () => {
    expect(actionErrorKey(new SellerApiError(409, "ILLEGAL_TRANSITION"))).toBe("claim.error.conflict");
    expect(actionErrorKey(new SellerApiError(500, "HTTP_500"))).toBe("claim.error.generic");
    expect(actionErrorKey(new Error("network"))).toBe("claim.error.generic");
  });
});

describe("formatDeadline", () => {
  it("renders Seoul wall-clock time and empty for missing values", () => {
    expect(formatDeadline("2026-12-04T03:00:00Z")).toBe("12. 4. 12:00");
    expect(formatDeadline(null)).toBe("");
  });
});
