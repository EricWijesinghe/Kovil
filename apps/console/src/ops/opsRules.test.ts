import { describe, expect, it } from "vitest";
import { canSubmitReason, REASON_MAX, REJECT_REASON_PRESET_KEYS } from "./opsRules";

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

describe("REJECT_REASON_PRESET_KEYS", () => {
  it("offers the four rejection presets, ending with a free-text option", () => {
    expect(REJECT_REASON_PRESET_KEYS).toEqual(["missingDocs", "nameMismatch", "bannedCategory", "other"]);
  });
});
