import { describe, expect, it } from "vitest";
import { SellerApiError } from "../apiError";
import { fixStep, parseRejection, reasonKey, rejectionFrom, shortProductNo } from "./resultRules";

describe("parseRejection", () => {
  it("reads every comma separated rule with its detail", () => {
    expect(parseRejection("PROHIBITED_WORD:100% 캐시미어 효과, MISSING_IMAGE")).toEqual([
      { code: "PROHIBITED_WORD", detail: "100% 캐시미어 효과" },
      { code: "MISSING_IMAGE", detail: "" },
    ]);
  });
  it("keeps colons after the first inside the detail", () => {
    expect(parseRejection("LABEL_MISSING:a:b")).toEqual([{ code: "LABEL_MISSING", detail: "a:b" }]);
  });
});

describe("rejectionFrom", () => {
  it("parses only an AUTO_CHECK_FAILED problem", () => {
    expect(rejectionFrom(new SellerApiError(422, "AUTO_CHECK_FAILED", "MISSING_VARIANT"))).toEqual([{ code: "MISSING_VARIANT", detail: "" }]);
    expect(rejectionFrom(new SellerApiError(400, "VALIDATION_FAILED", "x"))).toBeNull();
    expect(rejectionFrom(new SellerApiError(422, "AUTO_CHECK_FAILED", ""))).toEqual([{ code: "OTHER", detail: "" }]);
    expect(rejectionFrom(new Error("network"))).toBeNull();
  });
});

describe("fixStep", () => {
  it("points at the step that fixes the first reason", () => {
    expect(fixStep(parseRejection("PROHIBITED_WORD:x,MISSING_IMAGE"))).toBe(1);
    expect(fixStep(parseRejection("MISSING_IMAGE"))).toBe(4);
    expect(fixStep(parseRejection("MISSING_VARIANT"))).toBe(2);
    expect(fixStep(parseRejection("LABEL_MISSING:ingredients"))).toBe(3);
  });
  it("falls back to basic info for an unknown code", () => {
    expect(fixStep(parseRejection("SOMETHING_NEW"))).toBe(1);
  });
});

describe("reasonKey", () => {
  it("maps unknown codes to the generic line", () => {
    expect(reasonKey({ code: "MISSING_IMAGE", detail: "" })).toBe("MISSING_IMAGE");
    expect(reasonKey({ code: "NEW_RULE", detail: "" })).toBe("OTHER");
  });
});

describe("shortProductNo", () => {
  it("uses the id tail like the order screens", () => {
    expect(shortProductNo("01938a00-0000-7000-8000-0000abcd1234")).toBe("P-ABCD1234");
  });
});
