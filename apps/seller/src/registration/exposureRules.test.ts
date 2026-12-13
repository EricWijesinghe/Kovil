import { describe, expect, it } from "vitest";
import {
  attributeBody,
  buildDraftBody,
  EMPTY_EXPOSURE,
  exposureAttributes,
  labellingSpecs,
  measurementRows,
  parseTags,
  tagProblem,
  togglePick,
} from "./exposureRules";
import { EMPTY_DRAFT, type RegDraft } from "./RegistrationContext";

describe("togglePick", () => {
  it("adds then removes a value without touching the input", () => {
    const on = togglePick(EMPTY_EXPOSURE, "style", "minimal");
    expect(on.picks.style).toEqual(["minimal"]);
    expect(EMPTY_EXPOSURE.picks.style).toEqual([]);
    expect(togglePick(on, "style", "minimal").picks.style).toEqual([]);
  });
});

describe("parseTags", () => {
  it("splits the prototype hashtag input and drops repeats", () => {
    expect(parseTags("#숏자켓 #울자켓 #겨울아우터 #boxy, #Boxy")).toEqual(["숏자켓", "울자켓", "겨울아우터", "boxy"]);
  });
  it("is empty for blank input", () => {
    expect(parseTags("  # , ")).toEqual([]);
  });
});

describe("tagProblem", () => {
  it("limits the count and the length", () => {
    expect(tagProblem("#a #b")).toBeNull();
    expect(tagProblem(Array.from({ length: 21 }, (_, i) => `t${i}`).join(" "))).toBe("tooMany");
    expect(tagProblem("x".repeat(41))).toBe("tooLong");
  });
});

describe("exposureAttributes", () => {
  it("maps groups to the stored attribute keys and leaves empty groups out", () => {
    const exposure = { picks: { ...EMPTY_EXPOSURE.picks, style: ["minimal", "casual"], material: ["wool"], ageGroup: ["twenties"] }, tags: "#울자켓" };
    expect(exposureAttributes(exposure)).toEqual({ style: ["minimal", "casual"], materials: ["wool"], age_group: ["twenties"], tags: ["울자켓"] });
  });
});

describe("labellingSpecs", () => {
  it("drops the exposure keys every root category carries", () => {
    const specs = [{ key: "style" }, { key: "tags" }, { key: "materials" }, { key: "ingredients" }, { key: "material" }];
    expect(labellingSpecs(specs).map((s) => s.key)).toEqual(["ingredients", "material"]);
  });
});

describe("attributeBody", () => {
  it("sends booleans for BOOL, lists for TEXT_LIST and drops blank keys", () => {
    const specs = [
      { key: "ingredients", valueType: "LONG_TEXT" },
      { key: "vegan", valueType: "BOOL" },
      { key: "skin_type", valueType: "TEXT_LIST" },
      { key: "volume", valueType: "TEXT" },
    ] as const;
    expect(attributeBody(specs, { ingredients: " 정제수 ", vegan: "true", skin_type: "dry, oily", volume: " " })).toEqual({
      ingredients: "정제수",
      vegan: true,
      skin_type: ["dry", "oily"],
    });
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
  it("sends only the measurements entered, since every one is optional", () => {
    expect(measurementRows(["55", "66"], { "55": { chestCm: "", waistCm: "", lengthCm: "58" } })).toEqual([{ size: "55", lengthCm: 58 }, { size: "66" }]);
  });
});

describe("buildDraftBody", () => {
  const draft: RegDraft = {
    ...EMPTY_DRAFT,
    basic: { title: " 울 자켓 ", brand: "", categoryId: "c3", categorySlug: "jacket", categoryPath: "", priceKrw: "64400", description: "" },
    variants: [{ size: "55", color: "블랙", stock: "12" }],
    images: ["https://cdn.example/a.jpg"],
  };
  it("maps the draft to SellerProductDraft with the step 1 price and the default fit", () => {
    expect(buildDraftBody(draft, [])).toEqual({
      title: "울 자켓",
      brand: "",
      categoryId: "c3",
      priceKrw: 64400,
      fit: "regular",
      variants: [{ size: "55", color: "블랙", stock: 12 }],
      sizeChart: [],
      images: ["https://cdn.example/a.jpg"],
      shipping: { shipDueDays: null, shippingFeeKrw: null },
    });
  });
  it("carries the per-product 발송 기한 and 배송비", () => {
    const body = buildDraftBody({ ...draft, shipping: { shipDueDays: "5", shippingMode: "custom", shippingFeeKrw: "3000" } }, []);
    expect(body.shipping).toEqual({ shipDueDays: 5, shippingFeeKrw: 3000 });
  });
  it("sends no compare-at price (s-discount pins the previous price instead)", () => {
    expect(buildDraftBody(draft, [])).not.toHaveProperty("compareAtKrw");
  });
});
