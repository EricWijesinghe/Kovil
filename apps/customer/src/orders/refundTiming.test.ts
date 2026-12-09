import { describe, expect, it } from "vitest";
import { AUTO_CONFIRM_DAYS, autoConfirmAt, refundHelpOpen, refundWaitDays } from "./refundTiming";

describe("autoConfirmAt", () => {
  it("is seven days after delivery", () => {
    const at = autoConfirmAt("2026-12-01T09:00:00.000Z");
    expect(AUTO_CONFIRM_DAYS).toBe(7);
    expect(at.toISOString()).toBe("2026-12-08T09:00:00.000Z");
  });
});

describe("refund help window", () => {
  // Monday 2026-12-07 cancel: 10 business days later is Monday 2026-12-21.
  const cancelledAt = "2026-12-07T05:51:00.000Z";

  it("counts business days from the cancel time", () => {
    expect(refundWaitDays(cancelledAt, new Date("2026-12-14T05:51:00.000Z"))).toBe(5);
  });

  it("locks help before 10 business days and opens at 10", () => {
    expect(refundHelpOpen(cancelledAt, new Date("2026-12-18T05:51:00.000Z"))).toBe(false);
    expect(refundHelpOpen(cancelledAt, new Date("2026-12-21T05:51:00.000Z"))).toBe(true);
  });
});
