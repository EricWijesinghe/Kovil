import { describe, expect, it } from "vitest";
import { takedownStamp } from "./deletedView";

describe("takedownStamp", () => {
  it("shows month/day and time like the prototype's 12/8 11:20", () => {
    expect(takedownStamp(new Date(2026, 11, 8, 11, 20).toISOString())).toBe("12/8 11:20");
  });

  it("is blank when the takedown time is unknown", () => {
    expect(takedownStamp(null)).toBe("");
    expect(takedownStamp(undefined)).toBe("");
  });
});
