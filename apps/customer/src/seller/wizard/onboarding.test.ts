import { describe, expect, it } from "vitest";
import {
  emptyOnboarding, nextOnboardingStep, prevOnboardingStep, toApplicationBody, validateOnboarding, type OnboardingDraft,
} from "./onboarding";

const valid: OnboardingDraft = {
  ...emptyOnboarding,
  businessType: "CORP",
  displayName: " KOVIL Shop ",
  regNo: "220-81-62517",
  salesRegNo: "2024-서울강남-00123",
  representative: "홍길동",
  contact: "seller@example.com",
  contactPhone: "010-2345-6789",
  integrationSolution: "",
  road: "서울특별시 강남구 테헤란로 1",
  detail: "",
  postalCode: "06234",
};

describe("validateOnboarding", () => {
  it("passes a complete application form", () => {
    expect(validateOnboarding(valid)).toEqual([]);
  });

  it("requires the 통신판매업 number (prototype S-01 required field)", () => {
    expect(validateOnboarding({ ...valid, salesRegNo: "  " })).toEqual(["salesRegNoRequired"]);
  });

  it("requires a phone-shaped contact phone", () => {
    expect(validateOnboarding({ ...valid, contactPhone: "call me" })).toEqual(["contactPhoneInvalid"]);
    expect(validateOnboarding({ ...valid, contactPhone: "" })).toEqual(["contactPhoneInvalid"]);
  });

  it("flags an invalid 사업자등록번호 checksum", () => {
    expect(validateOnboarding({ ...valid, regNo: "2208162518" })).toEqual(["regNoInvalid"]);
  });

  it("flags a malformed 통신판매업 number", () => {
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

  it("omits the optional keys when empty (contract has additionalProperties false)", () => {
    const body = toApplicationBody(valid);
    expect(body).not.toHaveProperty("integrationSolution");
    expect(body.address).not.toHaveProperty("detail");
  });

  it("sends the contact phone and the integrated solution when chosen", () => {
    const body = toApplicationBody({ ...valid, integrationSolution: "SABANGNET", detail: "3층" });
    expect(body.contactPhone).toBe("010-2345-6789");
    expect(body.integrationSolution).toBe("SABANGNET");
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
