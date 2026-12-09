/** Minimal shape of a category node from GET /v1/categories. */
export interface CategoryNode {
  id: string;
  /** Optional so older fixtures still type-check; the API always sends it. */
  slug?: string;
  name: string;
  children: CategoryNode[];
}

/** Depth-first lookup of a category by its public id. Undefined when the id is not in the tree. */
export function findCategory(tree: readonly CategoryNode[], id: string): CategoryNode | undefined {
  for (const node of tree) {
    if (node.id === id) return node;
    const hit = findCategory(node.children, id);
    if (hit) return hit;
  }
  return undefined;
}

/** Depth-first lookup by slug, for facet rows that identify a category by slug. */
export function findCategoryBySlug(tree: readonly CategoryNode[], slug: string): CategoryNode | undefined {
  for (const node of tree) {
    if (node.slug === slug) return node;
    const hit = findCategoryBySlug(node.children, slug);
    if (hit) return hit;
  }
  return undefined;
}
