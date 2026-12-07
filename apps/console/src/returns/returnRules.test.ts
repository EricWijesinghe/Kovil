import { describe, expect, it } from "vitest";
import { pickupLabel, refundKrw, timelineFor, toReturnFilter } from "./returnRules";

describe("timelineFor", () => {
  it("marks done, current and pending along the happy path", () => {
    const steps = timelineFor("APPROVED");
    expect(steps.map((s) => s.state)).toEqual(["done", "current", "pending", "pending", "pending"]);
  });

  it("ends a rejected return after REQUESTED", () => {
    const steps = timelineFor("REJECTED");
    expect(steps).toEqual([
      { status: "REQUESTED", state: "done" },
      { status: "REJECTED", state: "terminal" },
    ]);
  });

  it("ends a failed inspection after RECEIVED", () => {
    const steps = timelineFor("INSPECTION_FAILED");
    expect(steps.at(-1)).toEqual({ status: "INSPECTION_FAILED", state: "terminal" });
    expect(steps.filter((s) => s.state === "done")).toHaveLength(4);
  });
});

describe("refundKrw", () => {
  it("returns the amount only for a completed return", () => {
    expect(refundKrw({ kind: "RETURN", status: "COMPLETED", refundAmountKrw: 39000 })).toBe(39000);
    expect(refundKrw({ kind: "RETURN", status: "RECEIVED", refundAmountKrw: null })).toBeUndefined();
    expect(refundKrw({ kind: "EXCHANGE", status: "COMPLETED", refundAmountKrw: null })).toBeUndefined();
  });
});

describe("pickupLabel", () => {
  it("joins carrier and tracking, or returns undefined when either is missing", () => {
    expect(pickupLabel({ pickupCarrier: "HANJIN", pickupTrackingNo: "1234-5678" })).toBe("HANJIN · 1234-5678");
    expect(pickupLabel({ pickupCarrier: null, pickupTrackingNo: "1234" })).toBeUndefined();
  });
});

describe("toReturnFilter", () => {
  it("maps blank selects to undefined", () => {
    expect(toReturnFilter("", "")).toEqual({ status: undefined, kind: undefined });
    expect(toReturnFilter("REQUESTED", "EXCHANGE")).toEqual({ status: "REQUESTED", kind: "EXCHANGE" });
  });
});
