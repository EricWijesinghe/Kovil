package com.kovil.shared.web;

import java.util.List;
import java.util.function.Function;

/** Cursor page envelope (ADR-004). {@code nextCursor} is null on the last page. */
public record CursorPage<T>(List<T> items, String nextCursor) {

  /**
   * Builds a page from {@code limit + 1} fetched rows. The extra row only signals that a next page
   * exists; the cursor encodes the position of the last returned item.
   */
  public static <T> CursorPage<T> of(List<T> fetched, int limit, Function<T, String> positionOf) {
    if (fetched.size() <= limit) {
      return new CursorPage<>(List.copyOf(fetched), null);
    }
    List<T> items = List.copyOf(fetched.subList(0, limit));
    String next = CursorCodec.encode(positionOf.apply(items.get(items.size() - 1)));
    return new CursorPage<>(items, next);
  }
}
