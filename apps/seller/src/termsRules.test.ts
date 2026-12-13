import { describe, expect, it } from "vitest";
import { SellerApiError } from "./apiError";
import { EMPTY_CHECKS, consentDraft, decideSellerGate, isAuthFailure, parseSellerTermsConsent, requiredChecked, toggleCheck, documentForRow } from "./termsRules";

describe("documentForRow", () => {
  const docs = [
    { kind: "SELLER_TERMS", version: "1", title: "판매자 이용약관", body: "제1조" },
    { kind: "SELLER_MARKETING", version: "1", title: "수신 동의", body: "..." },
  ];
  it("maps rows to their published kind", () => {
    expect(documentForRow(docs, "sellerTerms")?.title).toBe("판매자 이용약관");
    expect(documentForRow(docs, "marketing")?.kind).toBe("SELLER_MARKETING");
  });
  it("is null for the fee notice, unpublished kinds and while loading", () => {
    expect(documentForRow(docs, "feeNotice")).toBeNull();
    expect(documentForRow(docs, "personalData")).toBeNull();
    expect(documentForRow(undefined, "sellerTerms")).toBeNull();
  });
});

describe("parseSellerTermsConsent", () => {
  it("accepts a body that matches the contract", () => {
    expect(parseSellerTermsConsent({ termsVersion: "2026-12-seller-v1", accepted: false })).toEqual({
      termsVersion: "2026-12-seller-v1",
      accepted: false,
    });
  });

  it("fails closed on null, missing fields, or wrong types", () => {
    expect(parseSellerTermsConsent(null)).toBeNull();
    expect(parseSellerTermsConsent({ termsVersion: "v1" })).toBeNull();
    expect(parseSellerTermsConsent({ termsVersion: "v1", accepted: "true" })).toBeNull();
    expect(parseSellerTermsConsent({ termsVersion: 1, accepted: true })).toBeNull();
  });
});

describe("isAuthFailure", () => {
  it("is true only for 401 and 403 API errors", () => {
    expect(isAuthFailure(new SellerApiError(401, "UNAUTHORIZED"))).toBe(true);
    expect(isAuthFailure(new SellerApiError(403, "FORBIDDEN"))).toBe(true);
    expect(isAuthFailure(new SellerApiError(500, "INTERNAL"))).toBe(false);
    expect(isAuthFailure(new Error("network"))).toBe(false);
    expect(isAuthFailure(null)).toBe(false);
  });
});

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

describe("consentDraft", () => {
  it("sends the optional marketing choice with the required acceptance", () => {
    const all = { sellerTerms: true, feeNotice: true, personalData: true, marketing: true };
    expect(consentDraft("v1", all)).toEqual({ termsVersion: "v1", requiredAccepted: true, marketingOptIn: true });
  });

  it("reports marketing as false when the optional row is unchecked", () => {
    const required = { ...EMPTY_CHECKS, sellerTerms: true, feeNotice: true, personalData: true };
    expect(consentDraft("v1", required)).toEqual({ termsVersion: "v1", requiredAccepted: true, marketingOptIn: false });
  });

  it("never claims required acceptance the seller did not give", () => {
    expect(consentDraft("v1", { ...EMPTY_CHECKS, marketing: true }).requiredAccepted).toBe(false);
  });
});
