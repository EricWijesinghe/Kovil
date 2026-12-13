import { describe, expect, it } from "vitest";
import { shopTimeLine, todayFilterParams } from "./todayCardRules";

describe("shopTimeLine", () => {
  it("joins the shop and the Seoul registration time", () => {
    expect(shopTimeLine("디어민", "2026-12-08T02:10:00Z")).toBe("디어민 · 11:10");
    expect(shopTimeLine("", "2026-12-08T02:10:00Z")).toBe("11:10");
  });
});

describe("todayFilterParams", () => {
  it("drops the 전체 (blank) choices", () => {
    expect(todayFilterParams({ category: "", seller: "" })).toEqual({});
    expect(todayFilterParams({ category: "outer", seller: "" })).toEqual({ category: "outer" });
  });
});
