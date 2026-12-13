import { describe, expect, it } from "vitest";
import type { SellerProductListItem } from "../../../api/catalog";
import { categoriesOf, filterProducts, pNumber, productStatusView, type ProductTab, parseProductTab } from "./listView";

describe("productStatusView", () => {
  it("shows the status label for a live product without a note", () => {
    expect(productStatusView({ status: "LIVE", reviewNote: null })).toEqual({
      labelKey: "seller.product.status.LIVE",
      danger: false,
      note: null,
    });
  });

  it("shows the reviewer note and danger tone for a rejected product", () => {
    expect(productStatusView({ status: "REJECTED", reviewNote: "Photos are blurry" })).toEqual({
      labelKey: "seller.product.status.REJECTED",
      danger: true,
      note: "Photos are blurry",
    });
  });

  it("returns an empty note for a rejection without a reason so the screen can fall back", () => {
    expect(productStatusView({ status: "REJECTED", reviewNote: null }).note).toBe("");
  });

  it("hides a reviewer note on a non-rejected product", () => {
    expect(productStatusView({ status: "PENDING_REVIEW", reviewNote: "stale" }).note).toBeNull();
  });
});

describe("list tabs and filter", () => {
  const item = (over: Partial<SellerProductListItem>): SellerProductListItem =>
    ({
      id: "3f2a9c1e-0000-4000-8000-000000000000",
      title: "Linen shirt",
      category: "Tops",
      status: "LIVE",
      variants: [{ id: "v1", size: "M", color: "Blue", stock: 4 }],
      reviewNote: null,
      takedownReason: null,
      ...over,
    }) as SellerProductListItem;

  const live = item({ id: "a0000000-0000-4000-8000-000000000001", title: "Linen shirt" });
  const soldOut = item({ id: "b0000000-0000-4000-8000-000000000002", title: "Denim", category: "Bottoms", variants: [{ id: "v2", size: "M", color: "Black", stock: 0 }] });
  const paused = item({ id: "c0000000-0000-4000-8000-000000000003", title: "Wool coat", status: "PAUSED" });
  const removed = item({ id: "d0000000-0000-4000-8000-000000000004", title: "Knit", status: "TAKEN_DOWN" });
  const all = [live, soldOut, paused, removed];

  it("splits on sale, sold out, stopped and deleted", () => {
    const tabIds = (tab: ProductTab) => filterProducts(all, { tab, query: "", category: "" }).map((p) => p.id);
    expect(tabIds("ALL")).toHaveLength(4);
    expect(tabIds("ON_SALE")).toEqual([live.id]);
    expect(tabIds("SOLD_OUT")).toEqual([soldOut.id]);
    expect(tabIds("STOPPED")).toEqual([paused.id]);
    expect(tabIds("DELETED")).toEqual([removed.id]);
  });

  it("matches the search text against the title and the P-number", () => {
    expect(filterProducts(all, { tab: "ALL", query: " linen ", category: "" })).toEqual([live]);
    expect(filterProducts(all, { tab: "ALL", query: "P-A0000000", category: "" })).toEqual([live]);
  });

  it("narrows by category", () => {
    expect(filterProducts(all, { tab: "ALL", query: "", category: "Bottoms" })).toEqual([soldOut]);
  });

  it("lists each category once in order", () => {
    expect(categoriesOf(all)).toEqual(["Tops", "Bottoms"]);
  });

  it("builds the P-number from the first eight id digits", () => {
    expect(pNumber("3f2a9c1e-0000-4000-8000-000000000000")).toBe("P-3F2A9C1E");
  });
});

describe("parseProductTab", () => {
  it("opens the tab named in the link and falls back to ALL", () => {
    expect(parseProductTab("DELETED")).toBe("DELETED");
    expect(parseProductTab(["SOLD_OUT"])).toBe("SOLD_OUT");
    expect(parseProductTab("deleted")).toBe("ALL");
    expect(parseProductTab(undefined)).toBe("ALL");
  });
});
