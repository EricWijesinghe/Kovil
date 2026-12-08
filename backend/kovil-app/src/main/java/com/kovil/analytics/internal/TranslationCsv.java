package com.kovil.analytics.internal;

import com.kovil.analytics.api.AnalyticsDtos.ReviewEntry;
import com.kovil.shared.web.ApiException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;

/** RFC 4180 CSV for translation review. Pure, so round-trip and malformed input are unit tested. */
final class TranslationCsv {

  static final String INVALID = "ANALYTICS_INVALID_REVIEW";
  static final String[] HEADER = {"key", "source", "translation"};
  static final int MAX_ROWS = 2000;

  private TranslationCsv() {}

  /** Export: one row per pending key, English source, empty translation column for the reviewer. */
  static String write(Map<String, String> sourceByKey) {
    StringBuilder out = new StringBuilder();
    appendRow(out, HEADER);
    sourceByKey.keySet().stream()
        .sorted()
        .forEach(key -> appendRow(out, new String[] {key, sourceByKey.get(key), ""}));
    return out.toString();
  }

  /**
   * Upload: header must match, every key must exist in the pending fragments, no duplicates. Rows
   * with a blank translation are not reviewed yet and are skipped, not stored.
   */
  static List<ReviewEntry> parseUpload(String csv, Set<String> knownKeys) {
    List<String[]> rows = parse(csv);
    if (rows.isEmpty() || !Arrays.equals(rows.get(0), HEADER)) {
      throw invalid("header must be key,source,translation");
    }
    if (rows.size() - 1 > MAX_ROWS) {
      throw invalid("too many rows, max " + MAX_ROWS);
    }
    List<ReviewEntry> entries = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    for (String[] row : rows.subList(1, rows.size())) {
      if (row.length != HEADER.length) {
        throw invalid("every row needs exactly 3 columns");
      }
      String key = row[0].trim();
      if (!knownKeys.contains(key)) {
        throw invalid("unknown key: " + key);
      }
      if (!seen.add(key)) {
        throw invalid("duplicate key: " + key);
      }
      if (!row[2].isBlank()) {
        entries.add(new ReviewEntry(key, row[2].trim()));
      }
    }
    return entries;
  }

  /**
   * Parses quoted fields, doubled quotes, and LF or CRLF line endings. Rejects unterminated quotes.
   */
  static List<String[]> parse(String csv) {
    List<String[]> rows = new ArrayList<>();
    List<String> fields = new ArrayList<>();
    StringBuilder field = new StringBuilder();
    boolean quoted = false;
    boolean rowOpen = false;
    int i = 0;
    while (i < csv.length()) {
      char c = csv.charAt(i);
      if (quoted) {
        if (c == '"' && i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
          field.append('"');
          i++;
        } else if (c == '"') {
          quoted = false;
        } else {
          field.append(c);
        }
      } else if (c == '"') {
        quoted = true;
        rowOpen = true;
      } else if (c == ',') {
        fields.add(field.toString());
        field.setLength(0);
        rowOpen = true;
      } else if (c == '\n' || c == '\r') {
        if (c == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
          i++;
        }
        if (rowOpen || !fields.isEmpty() || field.length() > 0) {
          fields.add(field.toString());
          rows.add(fields.toArray(new String[0]));
        }
        fields.clear();
        field.setLength(0);
        rowOpen = false;
      } else {
        field.append(c);
        rowOpen = true;
      }
      i++;
    }
    if (quoted) {
      throw invalid("unterminated quoted field");
    }
    if (rowOpen || !fields.isEmpty() || field.length() > 0) {
      fields.add(field.toString());
      rows.add(fields.toArray(new String[0]));
    }
    return rows;
  }

  private static void appendRow(StringBuilder out, String[] cells) {
    for (int i = 0; i < cells.length; i++) {
      if (i > 0) {
        out.append(',');
      }
      out.append(escape(cells[i]));
    }
    out.append("\r\n");
  }

  private static String escape(String value) {
    boolean needsQuotes = value.matches("(?s).*[,\"\\r\\n].*");
    return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, INVALID, detail);
  }
}
