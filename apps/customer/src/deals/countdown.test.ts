import { describe, expect, it } from "vitest";
import { remaining, serverOffsetMs } from "./countdown";

describe("remaining", () => {
  const end = "2026-12-07T01:02:03Z";

  it("splits the gap into hours, minutes and seconds", () => {
    const now = Date.parse("2026-12-07T00:00:00Z");
    expect(remaining(end, now)).toEqual({ ended: false, hours: 1, minutes: 2, seconds: 3 });
  });

  it("reports ended at and after the end without going negative", () => {
    const end0 = Date.parse(end);
    expect(remaining(end, end0)).toEqual({ ended: true, hours: 0, minutes: 0, seconds: 0 });
    expect(remaining(end, end0 + 5000).seconds).toBe(0);
  });
});

describe("serverOffsetMs", () => {
  it("is the difference between server and device clocks", () => {
    expect(serverOffsetMs("2026-12-07T00:00:10Z", Date.parse("2026-12-07T00:00:00Z"))).toBe(10_000);
  });
});
