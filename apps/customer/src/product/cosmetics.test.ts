import { describe, expect, it } from "vitest";
import { cosmeticsView } from "./cosmetics";

describe("cosmeticsView", () => {
  it("shows the translated list and keeps the Korean original alongside", () => {
    const view = cosmeticsView({ ingredients: "[en] Water, Glycerin", originalIngredients: "정제수, 글리세린", expiryDate: "2028-01-31", manufacturer: "KOVIL" });
    expect(view).toEqual({ ingredients: "[en] Water, Glycerin", original: "정제수, 글리세린", expiryDate: "2028-01-31", manufacturer: "KOVIL" });
  });

  it("omits the duplicate original when no translation exists", () => {
    const view = cosmeticsView({ ingredients: "정제수", originalIngredients: "정제수" });
    expect(view.original).toBeNull();
    expect(view.expiryDate).toBeNull();
    expect(view.manufacturer).toBeNull();
  });
});
