package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.junit.jupiter.api.Test;

class InboxLinksTest {

  @Test
  void orderTemplatesDeepLinkToOrder() {
    assertThat(InboxLinks.kindFor(TemplateKey.ORDER_SHIPPED)).isEqualTo(InboxKind.ORDER);
    assertThat(InboxLinks.deepLink(TemplateKey.ORDER_SHIPPED, Map.of("orderNo", "abc")))
        .isEqualTo("/orders/abc");
  }

  @Test
  void missingOrderNoFallsBackToOrderList() {
    assertThat(InboxLinks.deepLink(TemplateKey.ORDER_PLACED, Map.of())).isEqualTo("/orders");
  }

  @Test
  void refundCompletedIsRefundKindLinkingToOrders() {
    assertThat(InboxLinks.kindFor(TemplateKey.REFUND_COMPLETED)).isEqualTo(InboxKind.REFUND);
    assertThat(InboxLinks.kindFor(TemplateKey.REFUND_COMPLETED).category())
        .isEqualTo(NotifyCategory.SERVICE);
    assertThat(InboxLinks.deepLink(TemplateKey.REFUND_COMPLETED, Map.of())).isEqualTo("/orders");
  }

  @Test
  void takedownNoticeDeepLinksToTheSellerDeletedScreen() {
    assertThat(InboxLinks.deepLink(TemplateKey.PRODUCT_TAKEN_DOWN, Map.of("productId", "p-1")))
        .isEqualTo("/(seller)/products/deleted/p-1");
  }

  @Test
  void marketingNoticeIsDealWithHomeLink() {
    assertThat(InboxLinks.kindFor(TemplateKey.MARKETING_NOTICE)).isEqualTo(InboxKind.DEAL);
    assertThat(InboxLinks.deepLink(TemplateKey.MARKETING_NOTICE, Map.of())).isEqualTo("/");
  }
}
