import { describe, expect, it } from "vitest";
import { cosmeticsAttributes, cosmeticsErrors, type CosmeticsDraft } from "./cosmeticsReg";

const filled: CosmeticsDraft = { ingredients: " Water, Glycerin ", expiryDate: "2028-01-31", manufacturer: "KOVIL" };

describe("cosmeticsErrors", () => {
  it("requires ingredients, expiry date and manufacturer for beauty", () => {
    expect(cosmeticsErrors("beauty", { ingredients: "", expiryDate: "", manufacturer: " " })).toEqual([
      "ingredientsRequired", "expiryRequired", "manufacturerRequired",
    ]);
  });

  it("rejects an expiry date that is not YYYY-MM-DD", () => {
    expect(cosmeticsErrors("beauty", { ...filled, expiryDate: "31/01/2028" })).toEqual(["expiryRequired"]);
  });

  it("passes a complete beauty draft and never blocks other categories", () => {
    expect(cosmeticsErrors("beauty", filled)).toEqual([]);
    expect(cosmeticsErrors("tops", { ingredients: "", expiryDate: "", manufacturer: "" })).toEqual([]);
  });
});

describe("cosmeticsAttributes", () => {
  it("maps a beauty draft to the server attribute keys, trimmed", () => {
    expect(cosmeticsAttributes("beauty", filled)).toEqual({
      ingredients: "Water, Glycerin", expiry_date: "2028-01-31", manufacturer: "KOVIL",
    });
  });

  it("sends nothing for other categories", () => {
    expect(cosmeticsAttributes("tops", filled)).toEqual({});
  });
});
