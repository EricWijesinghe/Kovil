import { describe, expect, it } from "vitest";
import {
  buildVariants, emptyProductDraft, nextProductStep, prevProductStep, toProductDraft, validateStep,
  type ProductWizardDraft,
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
  stock: { "s|black": 3, "m|white": 5 },
  sizeChart: [{ size: "S", chestCm: 52, lengthCm: 70 }, { size: "M", chestCm: 54, lengthCm: 72 }],
  originCountry: "KR",
};

describe("buildVariants", () => {
  it("expands size x colour and defaults missing stock to 0", () => {
    expect(buildVariants(good)).toEqual([
      { size: "S", color: "Black", stock: 3 },
      { size: "S", color: "White", stock: 0 },
      { size: "M", color: "Black", stock: 0 },
      { size: "M", color: "White", stock: 5 },
    ]);
  });

  it("matches stock keys case-insensitively", () => {
    expect(buildVariants({ ...good, stock: { "S|BLACK": 9 } })[0]?.stock).toBe(9);
  });
});

describe("validateStep", () => {
  it("passes a complete draft on every step", () => {
    for (const step of ["photos", "basics", "translation", "variants", "sizeChart", "shipping", "preview"] as const) {
      expect(validateStep(step, good)).toEqual([]);
    }
  });

  it("requires at least one https photo", () => {
    expect(validateStep("photos", { ...good, photos: [] })).toEqual(["photosRequired"]);
    expect(validateStep("photos", { ...good, photos: ["http://x.test/a.jpg"] })).toEqual(["photoInvalid"]);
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

  it("requires chest and length for every size before it can go on", () => {
    expect(validateStep("sizeChart", { ...good, sizeChart: [] })).toEqual(["measurementRequired"]);
    expect(validateStep("sizeChart", { ...good, sizeChart: [{ size: "S", chestCm: 52 }] })).toEqual(["measurementRequired"]);
    expect(validateStep("sizeChart", { ...good, sizeChart: [{ size: "S", chestCm: 52, lengthCm: 70 }] })).toEqual([]);
  });

  it("limits the optional English name on the translation step", () => {
    expect(validateStep("translation", { ...good, titleEn: "x".repeat(201) })).toEqual(["titleEnTooLong"]);
    expect(validateStep("translation", { ...good, titleEn: "" })).toEqual([]);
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

  it("sends the seller's English name only when one is set", () => {
    expect(toProductDraft({ ...good, titleEn: " Oversized shirt " }).titleEn).toBe("Oversized shirt");
    expect(toProductDraft({ ...good, titleEn: "  " })).not.toHaveProperty("titleEn");
  });
});

describe("product step navigation", () => {
  it("walks forward and backward, clamping at the ends", () => {
    expect(nextProductStep("photos")).toBe("basics");
    expect(nextProductStep("basics")).toBe("translation");
    expect(nextProductStep("preview")).toBe("preview");
    expect(prevProductStep("basics")).toBe("photos");
    expect(prevProductStep("photos")).toBe("photos");
  });
});
