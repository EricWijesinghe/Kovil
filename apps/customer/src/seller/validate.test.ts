import { describe, expect, it } from "vitest";
import { emptyDraft, validateDraft } from "./validate";

const valid = {
  ...emptyDraft(),
  title: "Linen shirt",
  brand: "Hanok Thread",
  categoryId: "tops",
  priceKrw: 39900,
  variants: [{ size: "M", color: "Black", stock: 3 }],
};

describe("validateDraft", () => {
  it("accepts a complete draft", () => {
    expect(validateDraft(valid)).toEqual([]);
  });

  it("flags missing title, bad price and no variants", () => {
    expect(validateDraft({ ...valid, title: "  ", priceKrw: 10.5, variants: [] })).toEqual(
      expect.arrayContaining(["titleRequired", "priceInvalid", "variantsRequired"]),
    );
  });

  it("rejects duplicate size and colour pairs case-insensitively", () => {
    const dup = [{ size: "M", color: "black", stock: 1 }, { size: "m", color: "Black", stock: 2 }];
    expect(validateDraft({ ...valid, variants: dup })).toContain("variantDuplicate");
  });

  it("rejects negative stock", () => {
    expect(validateDraft({ ...valid, variants: [{ size: "S", color: "Oat", stock: -1 }] })).toContain("stockInvalid");
  });
});
