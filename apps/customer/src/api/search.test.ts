import { describe, expect, it, vi } from "vitest";

vi.mock("./config", () => ({ USE_MOCK: true, DEMO: false }));

describe("mock search typo correction", () => {
  it("corrects a one-edit misspelling and returns the corrected results", async () => {
    const { searchCatalog } = await import("./search");
    const page = await searchCatalog({ q: "cardigen" } as never, null);
    expect(page.didYouMean).toBe("cardigan");
    expect(page.items.some((p) => p.title.includes("Cardigan"))).toBe(true);
  });

  it("leaves a query with no close word uncorrected and empty", async () => {
    const { searchCatalog } = await import("./search");
    const page = await searchCatalog({ q: "hanbok jacket wool" } as never, null);
    expect(page.didYouMean).toBeNull();
    expect(page.items).toEqual([]);
    expect(page.similar.length).toBeGreaterThan(0);
  });

  it("does not correct a query that already matches", async () => {
    const { searchCatalog } = await import("./search");
    const page = await searchCatalog({ q: "linen" } as never, null);
    expect(page.didYouMean).toBeNull();
    expect(page.items.length).toBeGreaterThan(0);
  });
});
