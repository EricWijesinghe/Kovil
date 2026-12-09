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

  static String render(List<CourierAddress> labels) {
    var out = new StringBuilder(BOM).append(HEADER).append("\r\n");
    for (CourierAddress a : labels) {
      // shortcut: delivery message is blank until checkout stores the buyer's memo and entrance
      // code.
      out.append(
              String.join(
                  ",",
                  cell(a.recipient()),
                  cell(a.phone()),
                  cell(a.postalCode()),
                  cell(a.roadAddress()),
                  cell(a.detail()),
                  cell("")))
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
