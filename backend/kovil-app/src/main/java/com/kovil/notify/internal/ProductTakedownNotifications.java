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
            "productTitle", event.title(),
            "reason.ko", koReason(event.reason()),
            "reason.en", enReason(event.reason())));
  }

  static String enReason(TakedownReason reason) {
    return switch (reason) {
      case FALSE_CLAIM -> "False claim";
      case MISSING_LABEL -> "Missing label";
      case PROHIBITED_ITEM -> "Prohibited item";
      case IMAGE_THEFT -> "Image theft";
      case PRICING_ERROR -> "Pricing error";
      case OTHER -> "Other";
    };
  }

  static String koReason(TakedownReason reason) {
    return switch (reason) {
      case FALSE_CLAIM -> "허위 신고";
      case MISSING_LABEL -> "라벨 누락";
      case PROHIBITED_ITEM -> "금지 상품";
      case IMAGE_THEFT -> "이미지 도용";
      case PRICING_ERROR -> "가격 오류";
      case OTHER -> "기타";
    };
  }
}
