import { describe, expect, it } from "vitest";
import {
  documentsComplete, emptyOnboarding, nextOnboardingStep, prevOnboardingStep, toApplicationBody,
  validateOnboarding, type OnboardingDraft,
} from "./onboarding";

const valid: OnboardingDraft = {
  ...emptyOnboarding,
  businessType: "CORP",
  displayName: " KOVIL Shop ",
  regNo: "220-81-62517",
  salesRegNo: "2024-서울강남-00123",
  representative: "홍길동",
  contact: "seller@example.com",
  contactPhone: "+82 10-1234-5678",
  integrationSolution: "",
  road: "서울특별시 강남구 테헤란로 1",
  detail: "",
  postalCode: "06234",
};

describe("validateOnboarding", () => {
  it("passes a complete draft", () => {
    expect(validateOnboarding(valid)).toEqual([]);
  });

  it("flags an invalid 사업자등록번호 checksum", () => {
    expect(validateOnboarding({ ...valid, regNo: "2208162518" })).toEqual(["regNoInvalid"]);
  });

  it("requires the mail-order report number", () => {
    expect(validateOnboarding({ ...valid, salesRegNo: "  " })).toEqual(["salesRegNoRequired"]);
  });

  it("flags a malformed mail-order report number", () => {
    expect(validateOnboarding({ ...valid, salesRegNo: "bad" })).toEqual(["salesRegNoInvalid"]);
  });

  it("requires a contact phone in a plausible format", () => {
    expect(validateOnboarding({ ...valid, contactPhone: "" })).toEqual(["contactPhoneInvalid"]);
    expect(validateOnboarding({ ...valid, contactPhone: "call me" })).toEqual(["contactPhoneInvalid"]);
  });

  it("caps the integrated management solution at 100 characters", () => {
    expect(validateOnboarding({ ...valid, integrationSolution: "a".repeat(100) })).toEqual([]);
    expect(validateOnboarding({ ...valid, integrationSolution: "a".repeat(101) })).toEqual(["integrationSolutionTooLong"]);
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
    expect(body.contactPhone).toBe("+82 10-1234-5678");
    expect(body.address).toEqual({ road: "서울특별시 강남구 테헤란로 1", postalCode: "06234" });
  });

  it("omits optional keys when empty (contract has additionalProperties false)", () => {
    const body = toApplicationBody(valid);
    expect(body).not.toHaveProperty("integrationSolution");
    expect(body.address).not.toHaveProperty("detail");
  });

  it("includes optional keys when filled", () => {
    const body = toApplicationBody({ ...valid, integrationSolution: " Cafe24 ", detail: "3층" });
    expect(body.integrationSolution).toBe("Cafe24");
    expect(body.address.detail).toBe("3층");
  });
});

describe("documentsComplete", () => {
  it("needs both registration certificates", () => {
    expect(documentsComplete({})).toBe(false);
    expect(documentsComplete({ BUSINESS_REG: true })).toBe(false);
    expect(documentsComplete({ BUSINESS_REG: true, SALES_REG: true })).toBe(true);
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
