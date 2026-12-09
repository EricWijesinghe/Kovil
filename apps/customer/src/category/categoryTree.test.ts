import { describe, expect, it } from "vitest";
import { findCategory, findCategoryBySlug, type CategoryNode } from "./categoryTree";

const TREE: CategoryNode[] = [
  {
    id: "clothes",
    name: "Clothes",
    children: [
      { id: "outer", name: "Outerwear", children: [{ id: "coats", name: "Coats", children: [] }] },
      { id: "knit", name: "Knit", children: [] },
    ],
  },
  { id: "beauty", slug: "beauty", name: "Beauty", children: [] },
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

describe("findCategoryBySlug", () => {
  it("finds a node by slug at any depth", () => {
    expect(findCategoryBySlug(TREE, "beauty")?.id).toBe("beauty");
    expect(findCategoryBySlug(TREE, "missing")).toBeUndefined();
  });
});
