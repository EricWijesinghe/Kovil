import { describe, expect, it } from "vitest";
import { reasonOf } from "./revealRules";

describe("reasonOf", () => {
  it("unwraps a JSON string reason stored in the audit row", () => {
    expect(reasonOf('"Delivery inquiry"')).toBe("Delivery inquiry");
  });

  it("shows plain text as-is and a missing reason as a dash", () => {
    expect(reasonOf("Other")).toBe("Other");
    expect(reasonOf(null)).toBe("—");
    expect(reasonOf("")).toBe("—");
  });
});
