import { describe, expect, it } from "vitest";
import { EMPTY_CHECKS, decideSellerGate, requiredChecked, toggleCheck } from "./termsRules";

describe("decideSellerGate", () => {
  it("sends applicants to the status page regardless of consent", () => {
    expect(decideSellerGate({ access: "applicant", consent: { status: "ready", accepted: true } })).toBe("apply");
    expect(decideSellerGate({ access: "applicant", consent: { status: "loading" } })).toBe("apply");
  });

  it("holds sellers while consent is loading or failed", () => {
    expect(decideSellerGate({ access: "seller", consent: { status: "loading" } })).toBe("wait");
    expect(decideSellerGate({ access: "seller", consent: { status: "error" } })).toBe("error");
  });

  it("routes unaccepted sellers to terms and accepted sellers into the shell", () => {
    expect(decideSellerGate({ access: "seller", consent: { status: "ready", accepted: false } })).toBe("terms");
    expect(decideSellerGate({ access: "seller", consent: { status: "ready", accepted: true } })).toBe("open");
  });
});

describe("requiredChecked", () => {
  it("is false until every required row is checked", () => {
    expect(requiredChecked(EMPTY_CHECKS)).toBe(false);
    const partial = toggleCheck(toggleCheck(EMPTY_CHECKS, "sellerTerms"), "feeNotice");
    expect(requiredChecked(partial)).toBe(false);
  });

  it("ignores the optional marketing row", () => {
    const allRequired = toggleCheck(toggleCheck(toggleCheck(EMPTY_CHECKS, "sellerTerms"), "feeNotice"), "personalData");
    expect(requiredChecked(allRequired)).toBe(true);
    expect(requiredChecked(EMPTY_CHECKS)).toBe(false);
  });
});

describe("toggleCheck", () => {
  it("returns a new object and leaves the input unchanged", () => {
    const next = toggleCheck(EMPTY_CHECKS, "marketing");
    expect(next.marketing).toBe(true);
    expect(EMPTY_CHECKS.marketing).toBe(false);
    expect(toggleCheck(next, "marketing").marketing).toBe(false);
  });
});
