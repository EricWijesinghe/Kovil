import { describe, expect, it } from "vitest";
import { canPublishSeed, MAX_SEED_BODY, parseProductIds } from "./seedRules";

const PID = "0190c1a2-3b4c-7d5e-8f60-112233445566";

describe("parseProductIds", () => {
  it("splits on commas and whitespace and drops duplicates", () => {
    expect(parseProductIds(`${PID}, ${PID}\n ${PID}`)).toEqual([PID]);
  });

  it("returns an empty list for blank input", () => {
    expect(parseProductIds("  ,  ")).toEqual([]);
  });
});

describe("canPublishSeed", () => {
  it("needs a non-blank body", () => {
    expect(canPublishSeed("   ", [])).toBe(false);
    expect(canPublishSeed("Summer edit", [])).toBe(true);
  });

  it("rejects bodies over the server limit", () => {
    expect(canPublishSeed("x".repeat(MAX_SEED_BODY + 1), [])).toBe(false);
  });

  it("rejects product ids that are not UUIDs", () => {
    expect(canPublishSeed("Look", [PID])).toBe(true);
    expect(canPublishSeed("Look", ["P-10231"])).toBe(false);
  });
});
