import { anomalyBreakdown, elapsedHours } from "./anomalyRules";

describe("elapsedHours", () => {
  it("counts whole hours since the reference instant", () => {
    const now = Date.parse("2026-12-08T00:00:00Z");
    expect(elapsedHours("2026-12-05T02:00:00Z", now)).toBe(70);
  });

  it("is null without a reference instant or a parseable one", () => {
    expect(elapsedHours(null, Date.now())).toBeNull();
    expect(elapsedHours("not-a-date", Date.now())).toBeNull();
  });

  it("never reports negative hours for a future instant", () => {
    expect(elapsedHours("2030-01-01T00:00:00Z", Date.parse("2026-01-01T00:00:00Z"))).toBe(0);
  });
});

describe("anomalyBreakdown", () => {
  it("groups the four categories into the dashboard split", () => {
    expect(
      anomalyBreakdown({ MISSING_ENTRY: 5, NOT_COLLECTED_48H: 4, DELIVERED_NO_COLLECTION: 1, DUPLICATE_TRACKING: 1 }),
    ).toEqual({ total: 11, missing: 5, uncollected: 4, other: 2 });
  });

  it("treats missing categories as zero", () => {
    expect(anomalyBreakdown({})).toEqual({ total: 0, missing: 0, uncollected: 0, other: 0 });
  });
});
