import { describe, expect, it } from "vitest";
import { emptyOnboarding, nextOnboardingStep, prevOnboardingStep, toApplicationBody, validateOnboarding, type OnboardingDraft, draftFromApplication } from "./onboarding";

const valid: OnboardingDraft = {
  ...emptyOnboarding,
  businessType: "CORP",
  displayName: " KOVIL Shop ",
  regNo: "220-81-62517",
  salesRegNo: "",
  representative: "홍길동",
  contact: "seller@example.com",
  road: "서울특별시 강남구 테헤란로 1",
  detail: "",
  postalCode: "06234",
};

describe("validateOnboarding", () => {
  it("passes a complete draft with an empty 통신판매업 number", () => {
    expect(validateOnboarding(valid)).toEqual([]);
  });

  it("flags an invalid 사업자등록번호 checksum", () => {
    expect(validateOnboarding({ ...valid, regNo: "2208162518" })).toEqual(["regNoInvalid"]);
  });

  it("flags a malformed 통신판매업 number when one is given", () => {
    expect(validateOnboarding({ ...valid, salesRegNo: "bad" })).toEqual(["salesRegNoInvalid"]);
  });

  it("requires a 5-digit postal code and non-blank required text", () => {
    const errors = validateOnboarding({ ...valid, postalCode: "1234", displayName: "   ", road: "" });
    expect(errors).toEqual(expect.arrayContaining(["postalCodeInvalid", "displayNameRequired", "roadRequired"]));
    expect(errors).toHaveLength(3);
  });
});

describe("toApplicationBody", () => {
  it("normalizes the reg number and trims text", () => {
    const body = toApplicationBody(valid);
    expect(body.regNo).toBe("2208162517");
    expect(body.displayName).toBe("KOVIL Shop");
    expect(body.address).toEqual({ road: "서울특별시 강남구 테헤란로 1", postalCode: "06234" });
  });

  it("omits optional keys when empty (contract has additionalProperties false)", () => {
    const body = toApplicationBody(valid);
    expect(body).not.toHaveProperty("salesRegNo");
    expect(body.address).not.toHaveProperty("detail");
  });

  it("includes optional keys when filled", () => {
    const body = toApplicationBody({ ...valid, salesRegNo: "2024-서울강남-00123", detail: "3층" });
    expect(body.salesRegNo).toBe("2024-서울강남-00123");
    expect(body.address.detail).toBe("3층");
  });
});

describe("onboarding step navigation", () => {
  it("moves forward and clamps at the last step", () => {
    expect(nextOnboardingStep("business")).toBe("bank");
    expect(nextOnboardingStep("review")).toBe("review");
  });

  it("moves back and clamps at the first step", () => {
    expect(prevOnboardingStep("documents")).toBe("bank");
    expect(prevOnboardingStep("business")).toBe("business");
  });
});

describe("draftFromApplication (S-02 resubmission prefill)", () => {
  it("restores the applicant's entries, mapping optional nulls to empty fields", () => {
    const draft = draftFromApplication({
      businessType: "CORP",
      displayName: "Dearmin",
      regNo: "2148600000",
      salesRegNo: null,
      representative: "Kim",
      contact: "cs@dearmin.kr",
      address: { road: "Seongsu-ro 1", detail: null, postalCode: "04780" },
    });
    expect(draft).toEqual({
      businessType: "CORP",
      displayName: "Dearmin",
      regNo: "2148600000",
      salesRegNo: "",
      representative: "Kim",
      contact: "cs@dearmin.kr",
      road: "Seongsu-ro 1",
      detail: "",
      postalCode: "04780",
    });
  });
});

