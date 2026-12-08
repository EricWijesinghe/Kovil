package com.kovil.order.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.springframework.http.HttpStatus;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Reads the first sheet of a seller tracking upload (.xlsx). Row 1 is the header; the columns are
 * matched by name (Korean or English). Blank rows are skipped. Cell values come back as text.
 */
final class XlsxShipmentSheet {

  static final int MAX_BYTES = 1024 * 1024;
  static final int MAX_ROWS = 500;
  private static final String SHEET = "xl/worksheets/sheet1.xml";
  private static final String STRINGS = "xl/sharedStrings.xml";

  /** One data row. {@code rowNumber} is the 1-based sheet row, for error reports. */
  record Row(int rowNumber, String orderNo, String carrierCode, String trackingNo) {}

  private XlsxShipmentSheet() {}

  static List<Row> read(byte[] xlsx) {
    if (xlsx == null || xlsx.length == 0) {
      throw invalid("file is empty");
    }
    if (xlsx.length > MAX_BYTES) {
      throw new ApiException(
          HttpStatus.PAYLOAD_TOO_LARGE, ErrorCode.IMPORT_INVALID, "file is larger than 1 MB");
    }
    Map<String, byte[]> parts = unzip(xlsx);
    byte[] sheet = parts.get(SHEET);
    if (sheet == null) {
      throw invalid("workbook has no first sheet");
    }
    List<String> shared = sharedStrings(parts.get(STRINGS));
    Map<Integer, Map<String, String>> rows = cells(sheet, shared);
    return toRows(rows);
  }

  private static List<Row> toRows(Map<Integer, Map<String, String>> rows) {
    Map<String, String> header = rows.getOrDefault(1, Map.of());
    String orderCol = column(header, "주문번호", "orderno", "order");
    String carrierCol = column(header, "택배사", "carrier", "carriercode");
    String trackingCol = column(header, "송장번호", "trackingno", "tracking");
    if (orderCol == null || carrierCol == null || trackingCol == null) {
      throw invalid("header must contain order number, carrier and tracking number columns");
    }
    List<Row> out = new ArrayList<>();
    for (Map.Entry<Integer, Map<String, String>> e : new java.util.TreeMap<>(rows).entrySet()) {
      if (e.getKey() == 1) {
        continue;
      }
      Map<String, String> cells = e.getValue();
      String order = cells.getOrDefault(orderCol, "").trim();
      String carrier = cells.getOrDefault(carrierCol, "").trim();
      String tracking = cells.getOrDefault(trackingCol, "").trim();
      if (order.isEmpty() && carrier.isEmpty() && tracking.isEmpty()) {
        continue;
      }
      if (out.size() >= MAX_ROWS) {
        throw invalid("sheet has more than " + MAX_ROWS + " rows");
      }
      out.add(new Row(e.getKey(), order, carrier, tracking));
    }
    return out;
  }

  /** Maps header text to column letter. Keys are the row-1 cells lowercased, without spaces. */
  private static String column(Map<String, String> header, String... names) {
    for (Map.Entry<String, String> h : header.entrySet()) {
      String text = h.getValue().replaceAll("\\s", "").toLowerCase(Locale.ROOT);
      for (String name : names) {
        if (text.equals(name.toLowerCase(Locale.ROOT))) {
          return h.getKey();
        }
      }
    }
    return null;
  }

  /** Returns cell values per row: row number to (column letter to text). */
  private static Map<Integer, Map<String, String>> cells(byte[] sheet, List<String> shared) {
    Document doc = parse(sheet);
    Map<Integer, Map<String, String>> rows = new HashMap<>();
    NodeList rowNodes = doc.getElementsByTagName("row");
    for (int i = 0; i < rowNodes.getLength(); i++) {
      Element row = (Element) rowNodes.item(i);
      String r = row.getAttribute("r");
      if (r.isEmpty()) {
        continue;
      }
      int rowNumber = Integer.parseInt(r);
      Map<String, String> cells = new HashMap<>();
      NodeList cellNodes = row.getElementsByTagName("c");
      for (int j = 0; j < cellNodes.getLength(); j++) {
        Element c = (Element) cellNodes.item(j);
        String ref = c.getAttribute("r");
        String col = ref.replaceAll("\\d", "");
        cells.put(col, cellText(c, shared));
      }
      rows.put(rowNumber, cells);
    }
    return rows;
  }

  private static String cellText(Element c, List<String> shared) {
    String type = c.getAttribute("t");
    if ("inlineStr".equals(type)) {
      return c.getTextContent();
    }
    NodeList v = c.getElementsByTagName("v");
    if (v.getLength() == 0) {
      return "";
    }
    String value = v.item(0).getTextContent();
    if ("s".equals(type)) {
      int idx = Integer.parseInt(value);
      if (idx < 0 || idx >= shared.size()) {
        throw invalid("shared string index out of range");
      }
      return shared.get(idx);
    }
    return value;
  }

  private static List<String> sharedStrings(byte[] xml) {
    List<String> out = new ArrayList<>();
    if (xml == null) {
      return out;
    }
    NodeList items = parse(xml).getElementsByTagName("si");
    for (int i = 0; i < items.getLength(); i++) {
      out.add(items.item(i).getTextContent());
    }
    return out;
  }

  private static Document parse(byte[] xml) {
    try {
      DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
      f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      f.setExpandEntityReferences(false);
      DocumentBuilder b = f.newDocumentBuilder();
      return b.parse(new ByteArrayInputStream(xml));
    } catch (ParserConfigurationException | SAXException | IOException | RuntimeException e) {
      throw invalid("workbook XML is not readable");
    }
  }

  private static Map<String, byte[]> unzip(byte[] xlsx) {
    Map<String, byte[]> parts = new HashMap<>();
    try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(xlsx))) {
      ZipEntry entry;
      while ((entry = zip.getNextEntry()) != null) {
        if (SHEET.equals(entry.getName()) || STRINGS.equals(entry.getName())) {
          parts.put(entry.getName(), readBounded(zip));
        }
      }
    } catch (IOException e) {
      throw invalid("file is not a valid .xlsx workbook");
    }
    return parts;
  }

  private static byte[] readBounded(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[8192];
    int n;
    while ((n = in.read(buf)) != -1) {
      out.write(buf, 0, n);
      if (out.size() > MAX_BYTES) {
        throw invalid("workbook part is too large");
      }
    }
    return out.toByteArray();
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.IMPORT_INVALID, detail);
  }
}
