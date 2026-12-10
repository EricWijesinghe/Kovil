import { describe, expect, it } from "vitest";
import { attributeBody, buildDraftBody, exposureProblem, measurementRows, type RegExposure } from "./exposureRules";
import type { RegDraft } from "./RegistrationContext";
import { EMPTY_DRAFT } from "./RegistrationContext";

const ok: RegExposure = { priceKrw: "52800", compareAtKrw: "", fit: "regular", originCountry: "KR" };

describe("exposureProblem", () => {
  it("passes a complete listing", () => {
    expect(exposureProblem(ok)).toBeNull();
  });
  it("needs a positive whole price", () => {
    expect(exposureProblem({ ...ok, priceKrw: "" })).toBe("price");
    expect(exposureProblem({ ...ok, priceKrw: "0" })).toBe("price");
    expect(exposureProblem({ ...ok, priceKrw: "1.5" })).toBe("price");
  });
  it("keeps compare-at at or above price when set", () => {
    expect(exposureProblem({ ...ok, compareAtKrw: "50000" })).toBe("compareAt");
    expect(exposureProblem({ ...ok, compareAtKrw: "52800" })).toBeNull();
  });
  it("accepts only the four fits", () => {
    expect(exposureProblem({ ...ok, fit: "" })).toBe("fit");
    expect(exposureProblem({ ...ok, fit: "tight" })).toBe("fit");
  });
  it("allows an empty origin, otherwise two capital letters", () => {
    expect(exposureProblem({ ...ok, originCountry: "" })).toBeNull();
    expect(exposureProblem({ ...ok, originCountry: "kr" })).toBe("originCountry");
  });
});

describe("measurementRows", () => {
  it("builds one row per size and keeps waist only when entered", () => {
    const rows = measurementRows(["55", "66"], {
      "55": { chestCm: "56", waistCm: "", lengthCm: "58" },
      "66": { chestCm: "58", waistCm: "50.5", lengthCm: "60" },
    });
    expect(rows).toEqual([
      { size: "55", chestCm: 56, lengthCm: 58 },
      { size: "66", chestCm: 58, waistCm: 50.5, lengthCm: 60 },
    ]);
  });
});

describe("buildDraftBody", () => {
  const draft: RegDraft = {
    ...EMPTY_DRAFT,
    basic: { title: " 울 자켓 ", brand: "", categoryId: "c3", categorySlug: "jacket", categoryPath: "", description: "" },
    variants: [{ size: "55", color: "블랙", stock: "12" }],
    images: ["https://cdn.example/a.jpg"],
  };
  it("maps the draft to SellerProductDraft, omitting blank optionals", () => {
    const body = buildDraftBody(draft, { ...ok, originCountry: "" }, []);
    expect(body).toEqual({
      title: "울 자켓",
      brand: "",
      categoryId: "c3",
      priceKrw: 52800,
      fit: "regular",
      variants: [{ size: "55", color: "블랙", stock: 12 }],
      sizeChart: [],
      images: ["https://cdn.example/a.jpg"],
    });
  });
  it("includes compare-at and origin when entered", () => {
    const body = buildDraftBody(draft, { ...ok, compareAtKrw: "60000" }, []);
    expect(body).toMatchObject({ compareAtKrw: 60000, originCountry: "KR" });
  });
});

describe("attributeBody", () => {
  it("sends booleans for BOOL and drops blank optional keys", () => {
    const specs = [
      { key: "ingredients", valueType: "LONG_TEXT" },
      { key: "vegan", valueType: "BOOL" },
      { key: "volume", valueType: "TEXT" },
    ] as const;
    expect(attributeBody(specs, { ingredients: " 정제수 ", vegan: "true", volume: " " })).toEqual({ ingredients: "정제수", vegan: true });
  });
});
