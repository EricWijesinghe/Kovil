package com.kovil.order.internal;

import com.kovil.address.api.CourierAddressPort.CourierAddress;
import java.util.List;

/**
 * Courier bulk-upload CSV. Every cell is quoted and formula-leading characters are neutralised,
 * since recipient and address are free text typed by buyers. The BOM lets Excel read Korean.
 */
final class ShippingLabelCsv {

  static final String BOM = String.valueOf((char) 0xFEFF);
  static final String HEADER = "수령인,연락처,우편번호,주소,상세주소,배송메시지";
  private static final String FORMULA_START = "=+-@\t\r";

  private ShippingLabelCsv() {}

  /** One waybill row: the courier address plus the Korean delivery message stored at checkout. */
  record Line(CourierAddress address, String deliveryMessage) {}

  static String render(List<Line> lines) {
    var out = new StringBuilder(BOM).append(HEADER).append("\r\n");
    for (Line line : lines) {
      CourierAddress a = line.address();
      out.append(
              String.join(
                  ",",
                  cell(a.recipient()),
                  cell(a.phone()),
                  cell(a.postalCode()),
                  cell(a.roadAddress()),
                  cell(a.detail()),
                  cell(line.deliveryMessage())))
          .append("\r\n");
    }
    return out.toString();
  }

  static String cell(String value) {
    String v = value == null ? "" : value;
    if (!v.isEmpty() && FORMULA_START.indexOf(v.charAt(0)) >= 0) {
      v = "'" + v;
    }
    return "\"" + v.replace("\"", "\"\"") + "\"";
  }
}
