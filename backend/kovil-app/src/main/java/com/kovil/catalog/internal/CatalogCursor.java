package com.kovil.catalog.internal;

import com.kovil.shared.web.CursorCodec;

/** Keyset position "sortKey|id". The sort key is the last row's sort value as text. */
record CatalogCursor(String sortKey, long id) {

  private static final char SEPARATOR = '|';

  String position() {
    return sortKey + SEPARATOR + id;
  }

  /** Returns null when no cursor was sent (first page). */
  static CatalogCursor decode(String cursor) {
    String raw = CursorCodec.decode(cursor);
    if (raw == null) {
      return null;
    }
    int at = raw.lastIndexOf(SEPARATOR);
    try {
      return new CatalogCursor(raw.substring(0, at), Long.parseLong(raw.substring(at + 1)));
    } catch (NumberFormatException | StringIndexOutOfBoundsException ex) {
      throw CatalogErrors.invalid("cursor");
    }
  }
}
