import { describe, expect, it } from "vitest";
import type { SizeReference } from "../api/types";
import { TOP_REFERENCE, quizSizeLabel, rowConversion, sizeLabel } from "./sizeConversion";

const SIXTY_SIX: SizeReference = { size: "66", us: "8", eu: "36", uk: "10", jp: "9" };
const refs: SizeReference[] = [SIXTY_SIX];

describe("rowConversion", () => {
  it("converts a Korean size into the member's system", () => {
    expect(rowConversion(refs, "66", "US")).toBe("US 8");
    expect(rowConversion(refs, "66", "JP")).toBe("JP 9");
  });

  it("returns null without a system, without a reference, or for letter sizes", () => {
    expect(rowConversion(refs, "66", null)).toBeNull();
    expect(rowConversion(refs, "99", "US")).toBeNull();
    expect(rowConversion(refs, "M", "EU")).toBeNull();
    expect(rowConversion(undefined, "66", "UK")).toBeNull();
  });
});

describe("sizeLabel", () => {
  it("shows the converted size with the Korean size in brackets", () => {
    expect(sizeLabel(refs, "66", "US")).toBe("US 8 (KR 66)");
  });

  it("falls back to the raw size label", () => {
    expect(sizeLabel(refs, "66", null)).toBe("66");
    expect(sizeLabel(refs, "M", "US")).toBe("M");
  });
});

describe("quizSizeLabel", () => {
  it("shows the chosen system size with the Korean size in parentheses", () => {
    expect(quizSizeLabel(SIXTY_SIX, "EU")).toBe("36 (66)");
  });

  it("shows only the Korean size before a system is chosen", () => {
    expect(quizSizeLabel(SIXTY_SIX, null)).toBe("66");
  });
});

describe("TOP_REFERENCE", () => {
  it("lists the four Korean top sizes the quiz offers", () => {
    expect(TOP_REFERENCE.map((r) => r.size)).toEqual(["55", "66", "77", "88"]);
  });
});
