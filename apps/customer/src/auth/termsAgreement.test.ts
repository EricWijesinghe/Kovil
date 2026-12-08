import { describe, expect, it } from "vitest";
import { allAgreed, requiredAgreed, toggleAll, toggleItem, type TermsState } from "./termsAgreement";

const NONE: TermsState = { terms: false, privacy: false, marketing: false };

describe("termsAgreement", () => {
  it("agree-to-all sets every item and clears them again", () => {
    const on = toggleAll(NONE);
    expect(allAgreed(on)).toBe(true);
    expect(toggleAll(on)).toEqual(NONE);
  });

  it("required items gate continue, optional marketing does not", () => {
    expect(requiredAgreed(toggleItem(NONE, "marketing"))).toBe(false);
    expect(requiredAgreed(toggleItem(toggleItem(NONE, "terms"), "privacy"))).toBe(true);
  });

  it("toggleItem does not mutate its input", () => {
    toggleItem(NONE, "terms");
    expect(NONE.terms).toBe(false);
  });
});
