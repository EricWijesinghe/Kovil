import { describe, expect, it } from "vitest";
import { EMPTY_CHECKS, decideSellerGate, parseTermsConsent, requiredChecked, toggleCheck } from "./termsModel";

describe("parseTermsConsent", () => {
  it("accepts the contract shape", () => {
    expect(parseTermsConsent({ termsVersion: "2026-12", accepted: false })).toEqual({ termsVersion: "2026-12", accepted: false });
  });

  it("fails closed on anything else", () => {
    expect(parseTermsConsent(null)).toBeNull();
    expect(parseTermsConsent({ termsVersion: 3, accepted: true })).toBeNull();
    expect(parseTermsConsent({ termsVersion: "v", accepted: "yes" })).toBeNull();
  });
});

describe("terms checks", () => {
  it("needs the three required rows, not the optional one", () => {
    const required = toggleCheck(toggleCheck(toggleCheck(EMPTY_CHECKS, "sellerTerms"), "feeNotice"), "personalData");
    expect(requiredChecked(required)).toBe(true);
    expect(requiredChecked(toggleCheck(EMPTY_CHECKS, "marketing"))).toBe(false);
    expect(requiredChecked(toggleCheck(required, "feeNotice"))).toBe(false);
  });

  it("never mutates the previous checks", () => {
    const next = toggleCheck(EMPTY_CHECKS, "sellerTerms");
    expect(EMPTY_CHECKS.sellerTerms).toBe(false);
    expect(next.sellerTerms).toBe(true);
  });
});

describe("decideSellerGate", () => {
  const ready = (accepted: boolean) => ({ status: "ready" as const, consent: { termsVersion: "v1", accepted } });

  it("keeps applicants on the application screens", () => {
    expect(decideSellerGate(false, ready(true))).toBe("apply");
  });

  it("asks a seller for the terms until accepted", () => {
    expect(decideSellerGate(true, { status: "loading" })).toBe("wait");
    expect(decideSellerGate(true, { status: "error" })).toBe("error");
    expect(decideSellerGate(true, ready(false))).toBe("terms");
    expect(decideSellerGate(true, ready(true))).toBe("open");
  });
});
