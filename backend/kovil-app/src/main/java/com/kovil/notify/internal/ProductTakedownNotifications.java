package com.kovil.notify.internal;

import com.kovil.catalog.api.ProductTakenDown;
import com.kovil.catalog.api.TakedownReason;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Tells the seller their product was taken down (SERVICE notice, so no marketing consent needed).
 * The AlimTalk/SMS channel is chosen by config in ChannelRouter; unconfigured, it stays dormant.
 */
@Component
class ProductTakedownNotifications {

  private final NotifyApi notify;

  ProductTakedownNotifications(NotifyApi notify) {
    this.notify = notify;
  }

  @EventListener
  void onProductTakenDown(ProductTakenDown event) {
    notify.enqueue(
        event.sellerUserId(),
        NotifyCategory.SERVICE,
        TemplateKey.PRODUCT_TAKEN_DOWN,
        Map.of(
            "productId", event.productId().toString(),
            "productTitle", event.title(),
            "reasonKo", reasonLabel(event.reason(), "ko"),
            "reasonEn", reasonLabel(event.reason(), "en")));
  }

  /** Seller-facing reason text per language, so the notice never shows a raw enum code. */
  static String reasonLabel(TakedownReason reason, String language) {
    boolean korean = "ko".equals(language);
    return switch (reason) {
      case FALSE_CLAIM -> korean ? "허위·과장 표현" : "False or exaggerated claims";
      case MISSING_LABEL -> korean ? "필수 표시 누락" : "Missing mandatory labels";
      case PROHIBITED_ITEM -> korean ? "판매 금지 상품" : "Prohibited item for sale";
      case IMAGE_THEFT -> korean ? "타인 이미지 도용" : "Image taken from someone else";
      case PRICING_ERROR -> korean ? "가격 오류" : "Pricing error";
      case OTHER -> korean ? "기타" : "Other";
    };
  }
}
