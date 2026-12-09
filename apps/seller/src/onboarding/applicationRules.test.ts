import { describe, expect, it } from "vitest";
import type { ApplicationForm } from "./applicationApi";
import { applicantView, validateApplicationDraft } from "./applicationRules";
import { toRequest } from "./applicationApi";

const form: ApplicationForm = {
  businessType: "CORP",
  displayName: "디어민",
  regNo: "214-86-12345",
  salesRegNo: "2024-서울성동-01234",
  representative: "김하나",
  contact: "cs@dearmin.kr",
  road: "서울 성동구 성수로 77",
  detail: "3층",
  postalCode: "04799",
};

describe("validateApplicationDraft", () => {
  it("accepts a complete form and tolerates hyphens in the registration number", () => {
    expect(validateApplicationDraft(form)).toEqual({});
  });

  it("requires a business type and a display name", () => {
    expect(validateApplicationDraft({ ...form, businessType: "" })).toEqual({ businessType: "required" });
    expect(validateApplicationDraft({ ...form, displayName: "   " })).toEqual({ displayName: "required" });
  });

  it("checks the registration number is ten digits", () => {
    expect(validateApplicationDraft({ ...form, regNo: "123" })).toEqual({ regNo: "format" });
  });

  it("checks the postal code is five digits", () => {
    expect(validateApplicationDraft({ ...form, postalCode: "4799" })).toEqual({ postalCode: "format" });
  });

  it("caps the display name at 100 characters", () => {
    expect(validateApplicationDraft({ ...form, displayName: "가".repeat(101) })).toEqual({ displayName: "tooLong" });
  });
});

describe("toRequest", () => {
  it("strips hyphens from the registration number and nests the address", () => {
    const body = toRequest(form);

    expect(body.regNo).toBe("2148612345");
    expect(body.address).toEqual({ road: "서울 성동구 성수로 77", detail: "3층", postalCode: "04799" });
  });

  it("sends null for blank optional fields", () => {
    const body = toRequest({ ...form, salesRegNo: " ", detail: "" });

    expect(body.salesRegNo).toBeNull();
    expect(body.address.detail).toBeNull();
  });
});

describe("applicantView", () => {
  it("maps a missing application to the form and each status to its screen", () => {
    expect(applicantView(null)).toBe("form");
    expect(applicantView("REQUESTED")).toBe("pending");
    expect(applicantView("VERIFYING")).toBe("pending");
    expect(applicantView("REJECTED")).toBe("rejected");
    expect(applicantView("APPROVED")).toBe("approved");
  });
});
