import { describe, expect, it } from "vitest";
import { analyticsAllowed, parseConsent, serializeConsent } from "./consent";

describe("consent", () => {
  it("allows analytics only after an explicit accept", () => {
    const accepted = serializeConsent(true, new Date("2026-12-07T00:00:00Z"));
    expect(analyticsAllowed(accepted)).toBe(true);
    expect(analyticsAllowed(serializeConsent(false, new Date()))).toBe(false);
  });

  it("treats missing or corrupt storage as no consent", () => {
    expect(analyticsAllowed(null)).toBe(false);
    expect(parseConsent("{not json")).toBeNull();
    expect(parseConsent('{"analytics":"yes","decidedAt":"x"}')).toBeNull();
  });
});
