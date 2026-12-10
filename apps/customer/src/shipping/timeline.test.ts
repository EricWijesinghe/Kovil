import { describe, expect, it } from "vitest";
import type { ShipmentEventView } from "../api/shipping";
import { buildTimeline, formatScanTime, latestScan } from "./timeline";

const states = (status: Parameters<typeof buildTimeline>[0]) => buildTimeline(status).steps.map((s) => s.state);
const scan = (status: ShipmentEventView["status"], occurredAt: string, location: string | null = null): ShipmentEventView => ({ status, occurredAt, location });

describe("buildTimeline", () => {
  it("marks steps before the current status as done", () => {
    expect(states("IN_TRANSIT")).toEqual(["done", "current", "todo", "todo"]);
  });
  it("marks every earlier step done on delivery", () => {
    expect(states("DELIVERED")).toEqual(["done", "done", "done", "current"]);
  });
  it("flags exception without a delivery step", () => {
    const result = buildTimeline("EXCEPTION");
    expect(result.exception).toBe(true);
    expect(result.steps[0]?.state).toBe("current");
  });
  it("attaches the latest scan of each step with its place", () => {
    const events = [
      scan("IN_TRANSIT", "2026-12-07T03:55:00+09:00", "Seongnam"),
      scan("IN_TRANSIT", "2026-12-07T22:10:00+09:00", "Gonjiam hub"),
      scan("OUT_FOR_DELIVERY", "2026-12-08T07:42:00+09:00", "Mapo branch"),
    ];
    const steps = buildTimeline("OUT_FOR_DELIVERY", events).steps;
    expect(steps[1]?.event?.location).toBe("Gonjiam hub");
    expect(steps[2]?.event?.location).toBe("Mapo branch");
    expect(steps[3]?.event).toBeNull();
  });
});

describe("latestScan", () => {
  it("returns null when the step has no scan", () => {
    expect(latestScan([], "DELIVERED")).toBeNull();
  });
});

describe("formatScanTime", () => {
  it("reads the scan in Seoul time", () => {
    // 22:10 UTC on Dec 7 is 07:10 on Dec 8 in Seoul.
    expect(formatScanTime("2026-12-07T22:10:00Z", "en-US")).toContain("Dec 8");
    expect(formatScanTime("2026-12-07T22:10:00Z", "en-US")).toContain("07:10");
  });
});
