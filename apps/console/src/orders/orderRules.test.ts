import { describe, expect, it } from "vitest";
import type { AdminOrderDetail } from "../api/types";
import { orderTimeline, refundState } from "./orderRules";

const base: AdminOrderDetail = {
  id: "o1",
  orderNo: "20261208-0001",
  status: "CANCELLED",
  totalKrw: 52800,
  buyerId: "b1",
  createdAt: "2026-12-08T05:32:00Z",
  cancelledAt: "2026-12-08T05:51:00Z",
  paymentMethod: "CARD",
  paymentStatus: "CANCELED",
  paidAt: "2026-12-08T05:32:30Z",
  paymentCanceledAt: "2026-12-08T05:51:10Z",
  refundedKrw: 52800,
};

describe("orderTimeline", () => {
  it("lists steps oldest first and skips missing timestamps", () => {
    expect(orderTimeline(base).map((s) => s.step)).toEqual(["CREATED", "PAID", "CANCELLED", "PAYMENT_CANCELED"]);
    expect(orderTimeline({ ...base, cancelledAt: null, paymentCanceledAt: null, paidAt: null }).map((s) => s.step)).toEqual(["CREATED"]);
  });

  it("does not mutate the input", () => {
    const copy = JSON.stringify(base);
    orderTimeline(base);
    expect(JSON.stringify(base)).toBe(copy);
  });
});

describe("refundState", () => {
  it("classifies none, partial and full refunds", () => {
    expect(refundState({ ...base, refundedKrw: 0 })).toBe("NONE");
    expect(refundState({ ...base, refundedKrw: 1000 })).toBe("PARTIAL");
    expect(refundState(base)).toBe("FULL");
  });
});
