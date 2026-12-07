package com.kovil.privacy.internal;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;

/**
 * Minimal JSON writer for the export document: maps, lists, strings, numbers, booleans and null.
 */
final class ExportJson {

  private static final int QUOTE = 0x22;
  private static final int BACKSLASH = 0x5C;
  private static final int LF = 0x0A;
  private static final int CR = 0x0D;
  private static final int TAB = 0x09;
  private static final int SPACE = 0x20;

  private ExportJson() {}

  static byte[] encode(Object value) {
    StringBuilder out = new StringBuilder();
    write(out, value);
    return out.toString().getBytes(StandardCharsets.UTF_8);
  }

  private static void write(StringBuilder out, Object value) {
    if (value == null) {
      out.append("null");
    } else if (value instanceof Map<?, ?> map) {
      writeObject(out, map);
    } else if (value instanceof Collection<?> list) {
      writeArray(out, list);
    } else if (value instanceof Number || value instanceof Boolean) {
      out.append(value);
    } else {
      writeString(out, value.toString());
    }
  }

  private static void writeObject(StringBuilder out, Map<?, ?> map) {
    out.append('{');
    boolean first = true;
    for (Map.Entry<?, ?> e : map.entrySet()) {
      if (!first) {
        out.append(',');
      }
      first = false;
      writeString(out, String.valueOf(e.getKey()));
      out.append(':');
      write(out, e.getValue());
    }
    out.append('}');
  }

  private static void writeArray(StringBuilder out, Collection<?> list) {
    out.append('[');
    boolean first = true;
    for (Object item : list) {
      if (!first) {
        out.append(',');
      }
      first = false;
      write(out, item);
    }
    out.append(']');
  }

  private static void writeString(StringBuilder out, String s) {
    out.append((char) QUOTE);
    for (char c : s.toCharArray()) {
      if (c == QUOTE || c == BACKSLASH) {
        out.append((char) BACKSLASH).append(c);
      } else if (c == LF) {
        out.append((char) BACKSLASH).append('n');
      } else if (c == CR) {
        out.append((char) BACKSLASH).append('r');
      } else if (c == TAB) {
        out.append((char) BACKSLASH).append('t');
      } else if (c < SPACE) {
        out.append((char) BACKSLASH).append('u').append(String.format("%04x", (int) c));
      } else {
        out.append(c);
      }
    }
    out.append((char) QUOTE);
  }
}
