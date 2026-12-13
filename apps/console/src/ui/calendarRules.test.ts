import { describe, expect, it } from "vitest";
import { isSelectable, monthCells, monthOf, shiftMonth } from "./calendarRules";

describe("monthCells", () => {
  it("starts on Monday and pads to whole weeks", () => {
    const cells = monthCells(2027, 0); // January 2027 starts on a Friday
    expect(cells.slice(0, 5)).toEqual([null, null, null, null, "2027-01-01"]);
    expect(cells.length % 7).toBe(0);
    expect(cells.filter(Boolean)).toHaveLength(31);
  });
});

describe("calendar helpers", () => {
  it("disables days before the earliest increase date", () => {
    expect(isSelectable("2027-01-06", "2027-01-07")).toBe(false);
    expect(isSelectable("2027-01-07", "2027-01-07")).toBe(true);
  });

  it("moves across year ends", () => {
    expect(shiftMonth(monthOf("2026-12-14"), 1)).toEqual({ year: 2027, month: 0 });
    expect(shiftMonth({ year: 2027, month: 0 }, -1)).toEqual({ year: 2026, month: 11 });
  });
});
