import { describe, expect, it } from "vitest";
import { buildVariants, photoErrors, variantErrors, type VariantAxes } from "./productDraft";

const good: VariantAxes = {
  sizes: ["S", "M"],
  colors: ["Black", "White"],
  stock: { "s|black": 3, "m|white": 5 },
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

describe("photoErrors", () => {
  it("requires at least one https photo", () => {
    expect(photoErrors({ photos: [] })).toEqual(["photosRequired"]);
    expect(photoErrors({ photos: ["http://insecure.example.com/a.jpg"] })).toEqual(["photoInvalid"]);
    expect(photoErrors({ photos: ["https://cdn.example.com/a.jpg"] })).toEqual([]);
  });
});

describe("variantErrors", () => {
  it("passes a complete option set", () => {
    expect(variantErrors(good)).toEqual([]);
  });

  it("requires a size and a colour", () => {
    expect(variantErrors({ ...good, sizes: [] })).toEqual(["variantsRequired"]);
    expect(variantErrors({ ...good, colors: [] })).toEqual(["variantsRequired"]);
  });

  it("rejects a duplicate size even when the case differs", () => {
    expect(variantErrors({ ...good, sizes: ["S", "s"] })).toContain("duplicateAxis");
  });

  it("rejects negative or fractional stock", () => {
    expect(variantErrors({ ...good, stock: { "s|black": -1 } })).toEqual(["stockInvalid"]);
    expect(variantErrors({ ...good, stock: { "s|black": 1.5 } })).toEqual(["stockInvalid"]);
  });

  it("caps the matrix at 200 variants", () => {
    const sizes = Array.from({ length: 21 }, (_, i) => `S${i}`);
    const colors = Array.from({ length: 10 }, (_, i) => `C${i}`);
    expect(variantErrors({ sizes, colors, stock: {} })).toContain("variantsTooMany");
  });
});
