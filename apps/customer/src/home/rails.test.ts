import { describe, expect, it } from "vitest";
import type { ProductSummary } from "../api/types";
import { mergeUnique } from "./rails";

const p = (id: string, priceKrw: number, compareAtKrw?: number): ProductSummary => ({ id, title: id, brand: "b", priceKrw, compareAtKrw, thumbnailUrl: "" });

describe("rails", () => {
  it("mergeUnique appends only new ids and does not mutate inputs", () => {
    const cur = [p("a", 1)];
    const merged = mergeUnique(cur, [p("a", 1), p("b", 2)]);
    expect(merged.map((x) => x.id)).toEqual(["a", "b"]);
    expect(cur).toHaveLength(1);
  });
});
