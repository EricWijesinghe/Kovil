import { describe, expect, it } from "vitest";
import { EN_TITLE_MAX, englishTitleError } from "./translationDraft";

describe("English title edit validation", () => {
  it("requires a non-blank title", () => {
    expect(englishTitleError("   ")).toBe("titleRequired");
  });

  it("rejects a title over the catalog limit", () => {
    expect(englishTitleError("x".repeat(EN_TITLE_MAX + 1))).toBe("titleTooLong");
  });

  it("accepts a trimmed title within the limit", () => {
    expect(englishTitleError("  Wool Coat  ")).toBeNull();
    expect(englishTitleError("x".repeat(EN_TITLE_MAX))).toBeNull();
  });
});
