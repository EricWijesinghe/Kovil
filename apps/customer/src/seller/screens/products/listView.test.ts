import { describe, expect, it } from "vitest";
import { productStatusView } from "./listView";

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
