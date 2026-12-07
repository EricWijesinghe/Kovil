import { describe, expect, it } from "vitest";
import { QUESTION_MAX, questionErrorKey } from "./askDraft";

describe("questionErrorKey", () => {
  it("rejects blank input", () => {
    expect(questionErrorKey("   ")).toBe("qna.err.empty");
  });

  it("rejects text over the server bound", () => {
    expect(questionErrorKey("a".repeat(QUESTION_MAX + 1))).toBe("qna.err.tooLong");
  });

  it("accepts a trimmed question within bounds", () => {
    expect(questionErrorKey("  Is the fit true to size?  ")).toBeNull();
  });
});
