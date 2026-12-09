package com.kovil.order.internal;

import com.kovil.order.api.OrderDtos.Order;
import com.kovil.order.api.OrderDtos.OrderItem;
import com.kovil.order.api.OrderDtos.SellerOrder;
import java.util.Locale;
import org.springframework.web.util.HtmlUtils;

/**
 * 거래명세서 as a self-contained HTML page (no PDF). Every buyer-, seller- and product-supplied string
 * goes through HtmlUtils.htmlEscape.
 */
public final class OrderStatementRenderer {

  private OrderStatementRenderer() {}

  public static String render(Order order) {
    StringBuilder html = new StringBuilder(2048);
    html.append("<!DOCTYPE html><html lang=\"ko\"><head><meta charset=\"utf-8\">")
        .append("<title>거래명세서 ")
        .append(esc(order.orderNo()))
        .append("</title>")
        .append(
            "<style>body{font-family:sans-serif;margin:24px}table{border-collapse:collapse;width:100%}")
        .append("td,th{border-bottom:1px solid #ddd;padding:6px;text-align:left}")
        .append(".r{text-align:right}</style></head><body>");
    html.append("<h1>거래명세서</h1>");
    html.append("<p>주문번호 ")
        .append(esc(order.orderNo()))
        .append("<br>주문일시 ")
        .append(esc(String.valueOf(order.createdAt())))
        .append("</p>");
    for (SellerOrder seller : order.sellers()) {
      appendSeller(html, seller);
    }
    if (order.cancelledAt() != null) {
      html.append("<h2>취소 확인서</h2><p>취소일시 ")
          .append(esc(String.valueOf(order.cancelledAt())))
          .append("<br>취소사유 ")
          .append(esc(order.cancelReason() == null ? "-" : order.cancelReason()))
          .append("<br>환불금액 ")
          .append(won(order.totalKrw()))
          .append("</p>");
    }
    html.append("<table><tr><td>상품금액</td><td class=\"r\">")
        .append(won(order.itemsKrw()))
        .append("</td></tr><tr><td>할인</td><td class=\"r\">-")
        .append(won(order.discountKrw()))
        .append("</td></tr><tr><td>배송비</td><td class=\"r\">")
        .append(won(order.shippingKrw()))
        .append("</td></tr><tr><th>합계</th><th class=\"r\">")
        .append(won(order.totalKrw()))
        .append("</th></tr></table></body></html>");
    return html.toString();
  }

  private static void appendSeller(StringBuilder html, SellerOrder seller) {
    html.append("<h2>판매자 주문 · ")
        .append(esc(seller.status()))
        .append("</h2><table>")
        .append("<tr><th>상품</th><th>옵션</th><th class=\"r\">수량</th>")
        .append("<th class=\"r\">단가</th><th class=\"r\">금액</th></tr>");
    for (OrderItem item : seller.items()) {
      html.append("<tr><td>")
          .append(esc(item.productTitle()))
          .append("</td><td>")
          .append(esc(item.size()))
          .append(" / ")
          .append(esc(item.color()))
          .append("</td><td class=\"r\">")
          .append(item.qty())
          .append("</td><td class=\"r\">")
          .append(won(item.unitPriceKrw()))
          .append("</td><td class=\"r\">")
          .append(won(item.lineTotalKrw()))
          .append("</td></tr>");
    }
    html.append("</table>");
  }

  private static String won(long krw) {
    return String.format(Locale.KOREA, "%,d원", krw);
  }

  private static String esc(String value) {
    return HtmlUtils.htmlEscape(value == null ? "" : value);
  }
}
