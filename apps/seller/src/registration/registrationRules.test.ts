import { describe, expect, it } from "vitest";
import { SellerApiError } from "../apiError";
import {
  EMPTY_BASIC,
  basicProblem,
  leafCategories,
  missingRequiredAttributes,
  parseCm,
  registrationOutcome,
  submitErrorKey,
  sizesMissingMeasure,
  uniqueSizes,
  variantProblem,
  type RegBasic,
  type RegVariant,
} from "./registrationRules";

const basic: RegBasic = { ...EMPTY_BASIC, title: "울 자켓", categoryId: "c1", categorySlug: "jacket", categoryPath: "여성 › 자켓" };
const v = (size: string, color = "블랙", stock = "3"): RegVariant => ({ size, color, stock });

describe("basicProblem", () => {
  it("passes a titled, categorised draft", () => {
    expect(basicProblem(basic)).toBeNull();
  });
  it("flags a blank title and a missing category", () => {
    expect(basicProblem({ ...basic, title: "   " })).toBe("title");
    expect(basicProblem({ ...basic, categoryId: "" })).toBe("category");
  });
  it("flags a title over 200 characters", () => {
    expect(basicProblem({ ...basic, title: "가".repeat(201) })).toBe("titleTooLong");
  });
});

describe("variantProblem", () => {
  it("passes a valid option list", () => {
    expect(variantProblem([v("55"), v("66")])).toBeNull();
  });
  it("requires at least one option", () => {
    expect(variantProblem([])).toBe("empty");
  });
  it("rejects a blank size or colour", () => {
    expect(variantProblem([v(" ")])).toBe("size");
    expect(variantProblem([v("55", "")])).toBe("color");
  });
  it("rejects stock that is not a whole number in range", () => {
    expect(variantProblem([v("55", "블랙", "-1")])).toBe("stock");
    expect(variantProblem([v("55", "블랙", "1.5")])).toBe("stock");
    expect(variantProblem([v("55", "블랙", "1000001")])).toBe("stock");
  });
  it("rejects the same size and colour twice", () => {
    expect(variantProblem([v("55"), v("55")])).toBe("duplicate");
  });
});

describe("uniqueSizes", () => {
  it("keeps first-seen order and drops duplicates", () => {
    expect(uniqueSizes([v("66"), v("55"), v("66", "네이비")])).toEqual(["66", "55"]);
  });
});

describe("parseCm", () => {
  it("accepts a number with at most one decimal", () => {
    expect(parseCm("56")).toBe(56);
    expect(parseCm(" 56.5 ")).toBe(56.5);
  });
  it("returns null for blank, decimals beyond one place, or negatives", () => {
    expect(parseCm("")).toBeNull();
    expect(parseCm("56.55")).toBeNull();
    expect(parseCm("-3")).toBeNull();
    expect(parseCm("1000")).toBeNull();
  });
});

describe("sizesMissingMeasure", () => {
  const full = { chestCm: "56", waistCm: "", lengthCm: "58" };
  it("passes when every size has chest and length", () => {
    expect(sizesMissingMeasure(["55", "66"], { "55": full, "66": full })).toEqual([]);
  });
  it("reports sizes with no row, a blank chest, or a blank length", () => {
    expect(sizesMissingMeasure(["55", "66", "77"], { "55": full, "66": { ...full, chestCm: "" } })).toEqual(["66", "77"]);
    expect(sizesMissingMeasure(["55"], { "55": { ...full, lengthCm: "" } })).toEqual(["55"]);
  });
});

describe("missingRequiredAttributes", () => {
  const specs = [
    { key: "ingredients", required: true },
    { key: "expiry_period", required: true },
    { key: "volume", required: false },
  ];
  it("lists required keys that are blank, ignoring optional ones", () => {
    expect(missingRequiredAttributes(specs, { ingredients: "정제수", expiry_period: "  " })).toEqual(["expiry_period"]);
  });
  it("returns nothing once every required key has a value", () => {
    expect(missingRequiredAttributes(specs, { ingredients: "정제수", expiry_period: "개봉 후 24개월" })).toEqual([]);
  });
});

describe("leafCategories", () => {
  const tree = [
    {
      id: "1",
      slug: "women",
      name: "여성",
      children: [
        {
          id: "2",
          slug: "outer",
          name: "아우터",
          children: [{ id: "3", slug: "jacket", name: "자켓", children: [] }],
        },
      ],
    },
  ];
  it("returns only leaves with a full path label", () => {
    expect(leafCategories(tree)).toEqual([{ id: "3", slug: "jacket", label: "여성 › 아우터 › 자켓" }]);
  });
});

describe("registrationOutcome", () => {
  it("treats review and live as accepted, everything else as failed", () => {
    expect(registrationOutcome("PENDING_REVIEW")).toBe("review");
    expect(registrationOutcome("LIVE")).toBe("review");
    expect(registrationOutcome("REJECTED")).toBe("failed");
    expect(registrationOutcome("DRAFT")).toBe("failed");
  });
});

describe("submitErrorKey", () => {
  it("maps known problem codes and falls back for anything else", () => {
    expect(submitErrorKey(new SellerApiError(409, "ILLEGAL_TRANSITION"))).toBe("illegal");
    expect(submitErrorKey(new SellerApiError(400, "VALIDATION_FAILED"))).toBe("validation");
    expect(submitErrorKey(new SellerApiError(500, "INTERNAL"))).toBe("generic");
    expect(submitErrorKey(new Error("network"))).toBe("generic");
  });
});
