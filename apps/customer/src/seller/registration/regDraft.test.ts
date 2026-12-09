import { beforeEach, describe, expect, it, vi } from "vitest";
import * as api from "../wizard/sellerApi";
import { cosmeticErrors, emptyRegDraft, imageErrors, isCreatable, parseTags, saveRegDraft, submitRegistration, toAttributes, type RegDraft } from "./regDraft";

vi.mock("../wizard/sellerApi", () => ({
  createSellerDraft: vi.fn(async () => ({ id: "p-1", status: "DRAFT", reviewNote: null, version: "1" })),
  updateSellerProduct: vi.fn(async () => ({ id: "p-1", status: "DRAFT", reviewNote: null, version: "2" })),
  putSellerProductAttributes: vi.fn(async () => ({})),
  submitSellerProduct: vi.fn(async () => ({ id: "p-1", status: "PENDING_REVIEW", reviewNote: null, version: "3" })),
}));

const full: RegDraft = {
  ...emptyRegDraft,
  title: " (Restock) Boxy jacket ",
  brand: "KOVIL",
  categoryId: "0190a1b2-0000-7000-8000-000000000001",
  priceKrw: 64400,
  exposure: { ...emptyRegDraft.exposure, style: ["minimal"] },
  tags: ["boxy"],
};

beforeEach(() => vi.clearAllMocks());

describe("saveRegDraft", () => {
  it("keeps the draft local while the create-required fields are missing", async () => {
    expect(await saveRegDraft("tok", null, { ...full, categoryId: "" }, "k")).toBeNull();
    expect(api.createSellerDraft).not.toHaveBeenCalled();
  });

  it("creates the DRAFT once the required fields are set, with trimmed title", async () => {
    expect(await saveRegDraft("tok", null, full, "k")).toBe("p-1");
    expect(api.createSellerDraft).toHaveBeenCalledWith("tok", expect.objectContaining({ title: "(Restock) Boxy jacket", brand: "KOVIL", variants: [] }), "k");
  });

  it("sends the size chart and English title with the create and with each PATCH", async () => {
    const chart = [{ size: "55", chestCm: 56, lengthCm: 58, shoulderCm: 48, sleeveCm: 57 }];
    const d = { ...full, sizeChart: chart, titleEn: "  Boxy jacket " };
    await saveRegDraft("tok", null, d, "k");
    expect(api.createSellerDraft).toHaveBeenCalledWith("tok", expect.objectContaining({ sizeChart: chart }), "k");
    await saveRegDraft("tok", "p-1", d, "k");
    expect(api.updateSellerProduct).toHaveBeenCalledWith("tok", "p-1", expect.objectContaining({ sizeChart: chart, titleEn: "Boxy jacket" }));
  });

  it("PATCHes the existing draft on later saves and never creates a second one", async () => {
    expect(await saveRegDraft("tok", "p-1", full, "k")).toBe("p-1");
    expect(api.updateSellerProduct).toHaveBeenCalledTimes(1);
    expect(api.createSellerDraft).not.toHaveBeenCalled();
  });
});

describe("submitRegistration", () => {
  it("saves, writes attributes, then submits in that order", async () => {
    const id = await submitRegistration("tok", "p-1", full, "k");
    expect(id).toBe("p-1");
    expect(api.putSellerProductAttributes).toHaveBeenCalledWith("tok", "p-1", { style: ["minimal"], tags: ["boxy"] });
    expect(api.submitSellerProduct).toHaveBeenCalledWith("tok", "p-1");
  });

  it("refuses to submit a draft that cannot be created", async () => {
    await expect(submitRegistration("tok", null, emptyRegDraft, "k")).rejects.toThrow("draft is not complete");
    expect(api.submitSellerProduct).not.toHaveBeenCalled();
  });
});

describe("imageErrors", () => {
  it("needs one https photo before the registration can move on", () => {
    expect(imageErrors({ ...full, images: [] })).toEqual(["imageRequired"]);
    expect(imageErrors({ ...full, images: ["http://cdn.example/a.jpg"] })).toEqual(["imageInvalid"]);
    expect(imageErrors({ ...full, images: ["https://cdn.example/a.jpg"] })).toEqual([]);
  });
});

describe("parseTags", () => {
  it("splits typed tags on commas and drops blanks", () => {
    expect(parseTags(" wool, ,boxy,")).toEqual(["wool", "boxy"]);
  });
});

describe("toAttributes and isCreatable", () => {
  it("drops empty exposure groups", () => {
    expect(toAttributes(full)).toEqual({ style: ["minimal"], tags: ["boxy"] });
  });

  it("needs title, brand, category and a positive price", () => {
    expect(isCreatable(full)).toBe(true);
    expect(isCreatable({ ...full, priceKrw: 0 })).toBe(false);
    expect(isCreatable({ ...full, brand: "  " })).toBe(false);
  });
});

const beauty: RegDraft = {
  ...full,
  categorySlug: "beauty",
  cosmetic: {
    ingredients: " 정제수, 글리세린 ", expiryPeriod: "개봉 후 24개월", manufacturer: "코스맥스(주)",
    distributor: "데르마와이", volume: "4g", manufactureInfo: "",
  },
  skinTypes: ["dry"],
};

describe("cosmetics labels (S-12)", () => {
  it("lists every empty required label for the beauty category", () => {
    expect(cosmeticErrors({ ...beauty, cosmetic: { ...beauty.cosmetic, ingredients: " ", volume: "" } }))
      .toEqual(["cosmetic.ingredients", "cosmetic.volume"]);
  });

  it("has no errors once the required labels are filled, and optional ones may stay empty", () => {
    expect(cosmeticErrors(beauty)).toEqual([]);
  });

  it("never asks for cosmetics labels outside the beauty category", () => {
    expect(cosmeticErrors({ ...full, categorySlug: "clothes" })).toEqual([]);
  });

  it("maps the filled labels to server attribute keys, trimmed, and skips empty optional ones", () => {
    expect(toAttributes(beauty)).toEqual({
      tags: ["boxy"],
      style: ["minimal"],
      ingredients: "정제수, 글리세린",
      expiry_period: "개봉 후 24개월",
      manufacturer: "코스맥스(주)",
      distributor: "데르마와이",
      volume: "4g",
      skin_type: ["dry"],
    });
  });

  it("omits cosmetics keys for a non-cosmetic category even if the step was filled earlier", () => {
    expect(toAttributes({ ...beauty, categorySlug: "clothes" })).toEqual({ style: ["minimal"], tags: ["boxy"] });
  });
});

describe("display attributes (S-11)", () => {
  it("stores the age group and materials under the server keys", () => {
    const d = { ...full, exposure: { ...emptyRegDraft.exposure, ageGroup: ["twenties"], material: ["wool"] } };
    expect(toAttributes(d)).toEqual({ age_group: ["twenties"], materials: ["wool"], tags: ["boxy"] });
  });

  it("does not send the size chart or colour as attributes", () => {
    const d = { ...full, sizeChart: [{ size: "55", chestCm: 50, lengthCm: 60 }], colorCode: "navy", colorName: "Navy" };
    expect(Object.keys(toAttributes(d))).not.toContain("sizeChart");
    expect(Object.keys(toAttributes(d))).not.toContain("color");
  });
});
