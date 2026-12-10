import { describe, expect, it } from "vitest";
import type { Order } from "../api/commerceTypes";
import {
  autoConfirmAt,
  cancelCertificatePath,
  hasCancelCertificate,
  isHelpOpen,
  latestDeliveredAt,
  refundBusinessDays,
  HELP_AFTER_BUSINESS_DAYS,
} from "./refundModel";

const seller = (deliveredAt: string | null) =>
  ({
    sellerId: "s1",
    status: "DELIVERED",
    items: [],
    shipment: deliveredAt
      ? { carrierCode: "CJ_LOGISTICS", trackingNo: "123456", shippedAt: "2026-12-01T00:00:00Z", deliveredAt }
      : null,
  }) as unknown as Order["sellers"][number];

describe("refund days come from the cancel time", () => {
  // Friday 2026-12-04 cancelled; Monday 2026-12-14 is 6 business days later (Mon-Fri counting).
  it("counts from cancelledAt, not from the order date", () => {
    const cancelledAt = "2026-12-04T03:00:00Z";
    expect(refundBusinessDays(cancelledAt, new Date("2026-12-14T03:00:00Z"))).toBe(6);
  });

  it("is zero until the order carries a cancel time", () => {
    expect(refundBusinessDays(null, new Date("2026-12-14T03:00:00Z"))).toBe(0);
    expect(refundBusinessDays(undefined, new Date("2026-12-14T03:00:00Z"))).toBe(0);
  });

  it("opens the help button only after ten business days", () => {
    expect(HELP_AFTER_BUSINESS_DAYS).toBe(10);
    expect(isHelpOpen(9)).toBe(false);
    expect(isHelpOpen(10)).toBe(true);
  });
});

describe("delivered split dates", () => {
  it("auto-confirm lands seven days after delivery", () => {
    expect(autoConfirmAt("2026-12-01T10:00:00Z").toISOString()).toBe("2026-12-08T10:00:00.000Z");
  });

  it("uses the latest delivery across seller splits", () => {
    const order = {
      sellers: [seller("2026-12-01T10:00:00Z"), seller("2026-12-03T09:00:00Z"), seller(null)],
    } as Pick<Order, "sellers">;
    expect(latestDeliveredAt(order)).toBe("2026-12-03T09:00:00.000Z");
  });

  it("is null when nothing has been delivered", () => {
    expect(latestDeliveredAt({ sellers: [seller(null)] } as Pick<Order, "sellers">)).toBeNull();
  });
});

describe("cancellation certificate", () => {
  it("is available only for a cancelled or refunded order with a cancel time", () => {
    expect(hasCancelCertificate({ status: "CANCELLED", cancelledAt: "2026-12-04T03:00:00Z" })).toBe(true);
    expect(hasCancelCertificate({ status: "REFUNDED", cancelledAt: "2026-12-04T03:00:00Z" })).toBe(true);
    expect(hasCancelCertificate({ status: "PAID", cancelledAt: null })).toBe(false);
  });

  it("is requested from the buyer-scoped PDF path", () => {
    expect(cancelCertificatePath("0190a000-0000-7000-8000-000000000001")).toBe(
      "/v1/orders/0190a000-0000-7000-8000-000000000001/cancel-certificate",
    );
  });
});
