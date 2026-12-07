import { describe, expect, it } from "vitest";
import { canSubmitReason, REASON_MAX } from "./opsRules";

describe("canSubmitReason", () => {
  it("rejects blank and whitespace-only reasons", () => {
    expect(canSubmitReason("")).toBe(false);
    expect(canSubmitReason("   ")).toBe(false);
  });

  it("accepts reasons up to the server limit", () => {
    expect(canSubmitReason("ok")).toBe(true);
    expect(canSubmitReason("a".repeat(REASON_MAX))).toBe(true);
    expect(canSubmitReason("a".repeat(REASON_MAX + 1))).toBe(false);
  });
});
