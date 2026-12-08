import { describe, expect, it } from "vitest";
import { findCategory, type CategoryNode } from "./categoryTree";

const TREE: CategoryNode[] = [
  {
    id: "clothes",
    name: "Clothes",
    children: [
      { id: "outer", name: "Outerwear", children: [{ id: "coats", name: "Coats", children: [] }] },
      { id: "knit", name: "Knit", children: [] },
    ],
  },
  { id: "beauty", name: "Beauty", children: [] },
];

describe("findCategory", () => {
  it("finds roots and nested children at any depth", () => {
    expect(findCategory(TREE, "beauty")?.name).toBe("Beauty");
    expect(findCategory(TREE, "coats")?.name).toBe("Coats");
  });

  it("returns undefined for an unknown id", () => {
    expect(findCategory(TREE, "missing")).toBeUndefined();
    expect(findCategory([], "clothes")).toBeUndefined();
  });
});
