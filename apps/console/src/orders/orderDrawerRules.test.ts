import { describe, expect, it } from "vitest";
import type { PaymentRefunds } from "../api/types";
import { DASH, cancelInfo, formatRateBp, isOverDeadline, timelineNewestFirst } from "./orderDrawerRules";

const payment = (over: Partial<PaymentRefunds>): PaymentRefunds => ({
  paymentId: "p",
  orderId: "o",
  status: "CANCELED",
  overseasCard: false,
  amountKrw: 1000,
  refundedKrw: 1000,
  canceledAt: null,
  refunds: [],
  ...over,
});

describe("orderDrawerRules", () => {
  it("formats basis points as percent and shows a dash when no settlement line exists", () => {
    expect(formatRateBp(340)).toBe("3.4%");
    expect(formatRateBp(300)).toBe("3%");
    expect(formatRateBp(null)).toBe(DASH);
  });

  it("flags only rows past the 48 hour line", () => {
    expect(isOverDeadline(48)).toBe(false);
    expect(isOverDeadline(49)).toBe(true);
  });

  it("takes the latest cancel instant and the last reported approval number", () => {
    const info = cancelInfo([
      payment({
        canceledAt: "2026-12-08T05:51:00Z",
        refunds: [
          { refundId: "a", amountKrw: 1, createdAt: "2026-12-08T05:50:00Z", approvalNo: "111" },
          { refundId: "b", amountKrw: 1, createdAt: "2026-12-08T05:51:00Z", approvalNo: null },
        ],
      }),
      payment({ canceledAt: "2026-12-07T01:00:00Z" }),
    ]);
    expect(info).toEqual({ canceledAt: "2026-12-08T05:51:00Z", approvalNo: "111" });
  });

  it("returns nulls when nothing was canceled", () => {
    expect(cancelInfo([payment({})])).toEqual({ canceledAt: null, approvalNo: null });
  });

  it("orders the timeline newest first without mutating input", () => {
    const history = [
      { status: "PAID", at: "2026-12-08T05:32:00Z" },
      { status: "CANCELLED", at: "2026-12-08T05:51:00Z" },
    ];
    const sorted = timelineNewestFirst(history);
    expect(sorted[0]?.status).toBe("CANCELLED");
    expect(history[0]?.status).toBe("PAID");
  });
});
