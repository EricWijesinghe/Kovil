import { describe, expect, it } from "vitest";
import type { ProductSummary } from "../api/types";
import { mergeUnique, newArrivals, RAIL_LIMIT, trending, underPrice } from "./rails";

const p = (id: string, priceKrw: number, compareAtKrw?: number): ProductSummary => ({ id, title: id, brand: "b", priceKrw, compareAtKrw, thumbnailUrl: "" });

describe("rails", () => {
  it("newArrivals keeps feed order and caps length", () => {
    const many = Array.from({ length: RAIL_LIMIT + 5 }, (_, i) => p(`${i}`, 1000));
    expect(newArrivals(many).map((x) => x.id)).toEqual(many.slice(0, RAIL_LIMIT).map((x) => x.id));
  });
  it("underPrice is strictly below the ceiling", () => {
    const ids = underPrice([p("a", 9_999), p("b", 10_000), p("c", 5_000)]).map((x) => x.id);
    expect(ids).toEqual(["a", "c"]);
  });
  it("trending ranks deepest discount first and skips items without a discount", () => {
    const ids = trending([p("low", 900, 1000), p("none", 500), p("deep", 500, 1000)]).map((x) => x.id);
    expect(ids).toEqual(["deep", "low"]);
  });
  it("mergeUnique appends only new ids and does not mutate inputs", () => {
    const cur = [p("a", 1)];
    const merged = mergeUnique(cur, [p("a", 1), p("b", 2)]);
    expect(merged.map((x) => x.id)).toEqual(["a", "b"]);
    expect(cur).toHaveLength(1);
  });
});
