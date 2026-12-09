import { beforeEach, describe, expect, it, vi } from "vitest";
import * as api from "../wizard/sellerApi";
import { emptyRegDraft, isCreatable, parseTags, saveRegDraft, submitRegistration, toAttributes, toVariants, type RegDraft } from "./regDraft";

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

  it("PATCHes the existing draft on later saves and never creates a second one", async () => {
    expect(await saveRegDraft("tok", "p-1", full, "k")).toBe("p-1");
    expect(api.updateSellerProduct).toHaveBeenCalledTimes(1);
    expect(api.createSellerDraft).not.toHaveBeenCalled();
  });

  it("PATCHes the size chart, linked colour and per-size stock", async () => {
    const linked: RegDraft = {
      ...full, sizeChart: [{ size: "55", chestCm: 56, lengthCm: 58 }, { size: "66" }],
      colorCode: "ivory", colorName: "크림", stock: { "55": 12 },
    };
    await saveRegDraft("tok", "p-1", linked, "k");
    expect(api.updateSellerProduct).toHaveBeenCalledWith("tok", "p-1", expect.objectContaining({
      sizeChart: linked.sizeChart,
      color: { code: "ivory", name: "크림" },
      variants: [
        { size: "55", color: "ivory", stock: 12 },
        { size: "66", color: "ivory", stock: 0 },
      ],
    }));
  });

  it("clears the colour and omits variants while the free name is unlinked", async () => {
    await saveRegDraft("tok", "p-1", { ...full, sizeChart: [{ size: "55" }], colorName: "먹색" }, "k");
    const patch = vi.mocked(api.updateSellerProduct).mock.calls[0]?.[2];
    expect(patch).toEqual(expect.objectContaining({ color: { code: null, name: null } }));
    expect(patch).not.toHaveProperty("variants");
  });
});

describe("submitRegistration", () => {
  it("saves, writes attributes, then submits in that order", async () => {
    const id = await submitRegistration("tok", "p-1", full, "k");
    expect(id).toBe("p-1");
    expect(api.putSellerProductAttributes).toHaveBeenCalledWith("tok", "p-1", { style: ["minimal"] });
    expect(api.submitSellerProduct).toHaveBeenCalledWith("tok", "p-1");
  });

  it("refuses to submit a draft that cannot be created", async () => {
    await expect(submitRegistration("tok", null, emptyRegDraft, "k")).rejects.toThrow("draft is not complete");
    expect(api.submitSellerProduct).not.toHaveBeenCalled();
  });
});

describe("parseTags", () => {
  it("splits typed tags on commas and drops blanks", () => {
    expect(parseTags(" wool, ,boxy,")).toEqual(["wool", "boxy"]);
  });
});

describe("toAttributes and isCreatable", () => {
  it("drops empty exposure groups and leaves sizes and colour to the product patch", () => {
    expect(toAttributes({ ...full, colorCode: "navy", colorName: "Navy", sizeChart: [{ size: "55" }] })).toEqual({ style: ["minimal"] });
  });

  it("needs title, brand, category and a positive price", () => {
    expect(isCreatable(full)).toBe(true);
    expect(isCreatable({ ...full, priceKrw: 0 })).toBe(false);
    expect(isCreatable({ ...full, brand: "  " })).toBe(false);
  });
});

describe("toVariants", () => {
  it("returns nothing until a standard colour is linked", () => {
    expect(toVariants({ ...full, sizeChart: [{ size: "55" }] })).toEqual([]);
  });
});
