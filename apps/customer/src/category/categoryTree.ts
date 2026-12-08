/** Minimal shape of a category node from GET /v1/categories. */
export interface CategoryNode {
  id: string;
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
