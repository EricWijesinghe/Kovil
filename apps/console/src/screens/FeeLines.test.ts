import { describe, expect, it } from "vitest";
import { EMPTY_DRAFT, planLine, type FeeLine } from "./FeeLines";
import { pgRateText } from "../fees/feeRules";

const NOW = new Date("2027-01-01T03:00:00Z");
const line = (overrides: Partial<FeeLine> = {}): FeeLine => ({
  key: "DOMESTIC_CARD",
  label: "국내 카드",
  rows: [],
  fallbackBp: 220,
  maxBp: 1000,
  save: async () => undefined,
  ...overrides,
});

describe("planLine", () => {
  it("allows a cut immediately, with no date", () => {
    const plan = planLine(line(), { ...EMPTY_DRAFT, input: "1.5" }, NOW);
    expect(plan).toMatchObject({ nextBp: 150, increase: false, canSave: true });
  });

  it("blocks an increase without a date inside the 30-day window", () => {
    const plan = planLine(line(), { ...EMPTY_DRAFT, input: "2.5", date: "2027-01-10" }, NOW);
    expect(plan.increase).toBe(true);
    expect(plan.canSave).toBe(false);
  });

  it("allows an increase dated on or after the notice window", () => {
    const plan = planLine(line(), { ...EMPTY_DRAFT, input: "2.5", date: "2027-01-31" }, NOW);
    expect(plan.canSave).toBe(true);
  });

  it("blocks saving while a change is already scheduled", () => {
    const pendingLine = line({ rows: [{ categoryId: null, rateBp: 250, effectiveFrom: "2027-02-01T00:00:00+09:00", pending: true }] });
    expect(planLine(pendingLine, { ...EMPTY_DRAFT, input: "1" }, NOW).canSave).toBe(false);
  });

  it("reports unknown current rate when no version and no default exist", () => {
    const plan = planLine(line({ fallbackBp: null }), { ...EMPTY_DRAFT, input: "1" }, NOW);
    expect(plan.known).toBe(false);
    expect(plan.canSave).toBe(false);
  });
});

describe("pgRateText", () => {
  it("shows the PG contract rate when set and a dash when not set", () => {
    expect(pgRateText(320)).toBe("3.2 %");
    expect(pgRateText(null)).toBe("-");
  });
});
