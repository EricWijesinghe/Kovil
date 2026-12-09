import { describe, expect, it } from "vitest";
import { demoCartLines, demoCartSellers } from "./demoCart";

describe("demoCartSellers", () => {
  it("groups demo lines by seller with identity and per-group subtotals", () => {
    const sellers = demoCartSellers(demoCartLines());
    expect(sellers.length).toBeGreaterThan(1);
    expect(new Set(sellers.map((s) => s.sellerId)).size).toBe(sellers.length);
    for (const s of sellers) {
      expect(s.identity.businessNo).toBeTruthy();
      expect(s.subtotalKrw).toBe(s.items.reduce((sum, i) => sum + i.lineTotalKrw, 0));
    }
    const total = sellers.reduce((sum, s) => sum + s.subtotalKrw, 0);
    expect(total).toBe(demoCartLines().reduce((sum, l) => sum + l.unitKrw * l.qty, 0));
  });
});
