/** Keeps categories that have a photo; a category without one is hidden, not drawn as an empty circle. */
export function categoriesWithPhoto<C extends { id: string }>(
  categories: readonly C[],
  photoOf: (id: string) => string | undefined,
): (C & { uri: string })[] {
  return categories.flatMap((c) => {
    const uri = photoOf(c.id);
    return uri ? [{ ...c, uri }] : [];
  });
}
