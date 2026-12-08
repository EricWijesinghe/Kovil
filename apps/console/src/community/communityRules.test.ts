import { describe, expect, it } from "vitest";
import { parseProductIds, validateSanction, validateSeed } from "./communityRules";

const ID_A = "0b8a6f4e-1c2d-4e5f-9a8b-7c6d5e4f3a2b";
const ID_B = "1c9b7a5f-2d3e-4f60-8b9c-8d7e6f5a4b3c";

describe("parseProductIds", () => {
  it("splits on commas and spaces and keeps UUIDs", () => {
    expect(parseProductIds(`${ID_A}, ${ID_B}`)).toEqual([ID_A, ID_B]);
  });
  it("rejects malformed entries and more than five ids", () => {
    expect(parseProductIds("P-10231")).toBeNull();
    expect(parseProductIds(Array(6).fill(ID_A).join(" "))).toBeNull();
  });
});

describe("validateSeed", () => {
  it("accepts a question without products", () => {
    expect(validateSeed("QUESTION", "How do I size up?", "", "")).toEqual({ ok: true, productIds: [] });
  });
  it("requires a photo key for OOTD posts", () => {
    expect(validateSeed("OOTD", "Winter layers", " ", "")).toEqual({ ok: false, error: "photo" });
  });
  it("rejects blank bodies", () => {
    expect(validateSeed("QUESTION", "   ", "", "")).toEqual({ ok: false, error: "body" });
  });
});

describe("validateSanction", () => {
  it("accepts a numeric member and a reason", () => {
    expect(validateSanction("88213", " spam ")).toEqual({ ok: true, userId: 88213, reason: "spam" });
  });
  it("rejects non-numeric members and blank reasons", () => {
    expect(validateSanction("M-88213", "spam")).toEqual({ ok: false, error: "member" });
    expect(validateSanction("88213", "")).toEqual({ ok: false, error: "reason" });
  });
});
