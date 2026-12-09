import { describe, expect, it } from "vitest";
import {
  buildVariants, emptyProductDraft, linkColor, matchStandardColor, nextProductStep, prevProductStep,
  toProductDraft, validateStep, type ProductWizardDraft,
} from "./productDraft";

const good: ProductWizardDraft = {
  ...emptyProductDraft,
  photos: ["https://cdn.example.com/a.jpg"],
  titleKo: "오버핏 셔츠",
  titleEn: "Oversized shirt",
  brand: "KOVIL",
  categoryId: "0190a1b2-0000-7000-8000-000000000001",
  priceKrw: 39000,
  sizes: ["S", "M"],
  colors: ["Black", "White"],
  colorLinks: { black: "black", white: "white" },
  stock: { "s|black": 3, "m|white": 5 },
  sizeChart: [{ size: "S", chestCm: 52, lengthCm: 70 }, { size: "M", chestCm: 54 }],
  originCountry: "KR",
};

describe("buildVariants", () => {
  it("expands size x colour and defaults missing stock to 0", () => {
    expect(buildVariants(good)).toEqual([
      { size: "S", color: "Black", colorStandard: "black", stock: 3 },
      { size: "S", color: "White", colorStandard: "white", stock: 0 },
      { size: "M", color: "Black", colorStandard: "black", stock: 0 },
      { size: "M", color: "White", colorStandard: "white", stock: 5 },
    ]);
  });

  it("matches stock keys case-insensitively", () => {
    expect(buildVariants({ ...good, stock: { "S|BLACK": 9 } })[0]?.stock).toBe(9);
  });
});

describe("validateStep", () => {
  it("passes a complete draft on every step", () => {
    for (const step of ["photos", "basics", "variants", "sizeChart", "shipping", "preview"] as const) {
      expect(validateStep(step, good)).toEqual([]);
    }
  });

  it("requires at least one https photo", () => {
    expect(validateStep("photos", { ...good, photos: [] })).toEqual(["photosRequired"]);
    expect(validateStep("photos", { ...good, photos: ["http://x.test/a.jpg"] })).toEqual(["photoInvalid"]);
  });

  it("requires every free colour name to be linked to a standard colour", () => {
    expect(validateStep("variants", { ...good, colorLinks: { black: "black" } })).toEqual(["colorUnlinked"]);
  });

  it("matches a free colour name to a standard colour by code, English or Korean name", () => {
    const options = [{ code: "ivory", nameEn: "Ivory", nameKo: "아이보리" }];
    expect(matchStandardColor("  IVORY ", options)).toBe("ivory");
    expect(matchStandardColor("아이보리", options)).toBe("ivory");
    expect(matchStandardColor("크림", options)).toBeUndefined();
    expect(linkColor(emptyProductDraft, "크림", "ivory").colorLinks).toEqual({ 크림: "ivory" });
  });

  it("rejects a duplicate size even when the case differs", () => {
    expect(validateStep("variants", { ...good, sizes: ["S", "s"] })).toContain("duplicateAxis");
  });

  it("rejects negative or fractional stock", () => {
    expect(validateStep("variants", { ...good, stock: { "s|black": -1 } })).toEqual(["stockInvalid"]);
    expect(validateStep("variants", { ...good, stock: { "s|black": 1.5 } })).toEqual(["stockInvalid"]);
  });

  it("caps the matrix at 200 variants", () => {
    const sizes = Array.from({ length: 21 }, (_, i) => `S${i}`);
    const colors = Array.from({ length: 10 }, (_, i) => `C${i}`);
    expect(validateStep("variants", { ...good, sizes, colors })).toContain("variantsTooMany");
  });

  it("rejects a size chart with duplicate sizes or negative measures", () => {
    expect(validateStep("sizeChart", { ...good, sizeChart: [{ size: "S" }, { size: "s" }] })).toEqual(["sizeChartDuplicate"]);
    expect(validateStep("sizeChart", { ...good, sizeChart: [{ size: "S", chestCm: -1 }] })).toEqual(["sizeChartInvalid"]);
  });

  it("requires price of at least 100 KRW and an integer", () => {
    expect(validateStep("basics", { ...good, priceKrw: 99 })).toEqual(["priceInvalid"]);
    expect(validateStep("basics", { ...good, priceKrw: 1000.5 })).toEqual(["priceInvalid"]);
  });

  it("preview aggregates every step's errors", () => {
    const errors = validateStep("preview", { ...good, photos: [], brand: "" });
    expect(errors).toEqual(expect.arrayContaining(["photosRequired", "brandInvalid"]));
  });
});

describe("toProductDraft", () => {
  it("maps to the contract body without optional empties", () => {
    const body = toProductDraft({ ...good, description: "  ", originCountry: "" });
    expect(body.title).toBe("오버핏 셔츠");
    expect(body.images).toEqual(good.photos);
    expect(body.variants).toHaveLength(4);
    expect(body).not.toHaveProperty("description");
    expect(body).not.toHaveProperty("originCountry");
  });
});

describe("product step navigation", () => {
  it("walks forward and backward, clamping at the ends", () => {
    expect(nextProductStep("photos")).toBe("basics");
    expect(nextProductStep("preview")).toBe("preview");
    expect(prevProductStep("basics")).toBe("photos");
    expect(prevProductStep("photos")).toBe("photos");
  });
});
