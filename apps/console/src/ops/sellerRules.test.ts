import { describe, expect, it } from "vitest";
import type { SellerItem } from "../api/types";
import { isAboveSoldOutLimit, isPendingReview, sellerSortCompare, sellerTabFilter } from "./sellerRules";

const S = (id: string, kyc: SellerItem["kyc"], soldOutRatePercent: number): SellerItem => ({
  id, shopName: id, kyc, createdAt: "2026-12-01T00:00:00Z", soldOutRatePercent,
});

const ITEMS = [S("a", "L1", 1), S("b", "PENDING_L2", 6.2), S("c", "L2_APPROVED", 0)];

describe("isAboveSoldOutLimit", () => {
  it("warns only strictly above the 5% limit", () => {
    expect(isAboveSoldOutLimit(5)).toBe(false);
    expect(isAboveSoldOutLimit(5.1)).toBe(true);
  });
});

describe("pending review tab", () => {
  it("keeps only sellers waiting for an L2 decision", () => {
    expect(ITEMS.filter(sellerTabFilter("PENDING")).map((s) => s.id)).toEqual(["b"]);
    expect(isPendingReview(S("x", "NONE", 0))).toBe(false);
  });

  it("all tab keeps every seller", () => {
    expect(ITEMS.filter(sellerTabFilter("ALL"))).toHaveLength(3);
  });
});

describe("sold-out sort", () => {
  it("orders highest sold-out rate first", () => {
    const sorted = [...ITEMS].sort(sellerSortCompare("SOLD_OUT_DESC"));
    expect(sorted.map((s) => s.id)).toEqual(["b", "a", "c"]);
  });

  it("default sort keeps server order", () => {
    const sorted = [...ITEMS].sort(sellerSortCompare("NONE"));
    expect(sorted.map((s) => s.id)).toEqual(["a", "b", "c"]);
  });
});
