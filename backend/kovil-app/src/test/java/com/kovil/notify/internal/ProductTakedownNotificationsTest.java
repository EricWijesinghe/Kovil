package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.catalog.api.ProductTakenDown;
import com.kovil.catalog.api.TakedownReason;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductTakedownNotificationsTest {

  /** Fake provider: records what would be queued, never sends. */
  private static final class FakeNotifyApi implements NotifyApi {
    final List<Map<String, String>> variables = new ArrayList<>();
    final List<Long> recipients = new ArrayList<>();
    final List<TemplateKey> keys = new ArrayList<>();

    @Override
    public boolean enqueue(
        long userId, NotifyCategory category, TemplateKey key, Map<String, String> vars) {
      assertThat(category).isEqualTo(NotifyCategory.SERVICE);
      recipients.add(userId);
      keys.add(key);
      variables.add(vars);
      return true;
    }

    @Override
    public boolean enqueueOnce(
        long userId,
        NotifyCategory category,
        TemplateKey key,
        Map<String, String> vars,
        String dedupeKey) {
      return enqueue(userId, category, key, vars);
    }
  }

  @Test
  void takedownQueuesServiceNoticeToTheSeller() {
    FakeNotifyApi fake = new FakeNotifyApi();
    ProductTakedownNotifications listener = new ProductTakedownNotifications(fake);

    UUID productId = UUID.randomUUID();
    listener.onProductTakenDown(
        new ProductTakenDown(productId, 55L, "Linen shirt", TakedownReason.IMAGE_THEFT));

    assertThat(fake.recipients).containsExactly(55L);
    assertThat(fake.keys).containsExactly(TemplateKey.PRODUCT_TAKEN_DOWN);
    assertThat(fake.variables.get(0))
        .containsEntry("productId", productId.toString())
        .containsEntry("productTitle", "Linen shirt")
        .containsEntry("reasonKo", "타인 이미지 도용")
        .containsEntry("reasonEn", "Image taken from someone else");
  }

  @Test
  void everyReasonHasAKoreanAndEnglishLabel() {
    for (TakedownReason reason : TakedownReason.values()) {
      assertThat(ProductTakedownNotifications.reasonLabel(reason, "ko")).isNotBlank();
      assertThat(ProductTakedownNotifications.reasonLabel(reason, "en")).isNotBlank();
    }
    assertThat(ProductTakedownNotifications.reasonLabel(TakedownReason.PRICING_ERROR, "ko"))
        .isEqualTo("가격 오류");
  }

  @Test
  void takedownTemplateRendersInEnglishAndKorean() {
    Map<String, String> vars =
        Map.of("productTitle", "Linen shirt", "reasonKo", "가격 오류", "reasonEn", "Pricing error");

    assertThat(TemplateCatalog.render(TemplateKey.PRODUCT_TAKEN_DOWN, "en-US", vars).body())
        .contains("\"Linen shirt\"")
        .contains("Reason: Pricing error")
        .doesNotContain("PRICING_ERROR");
    assertThat(TemplateCatalog.render(TemplateKey.PRODUCT_TAKEN_DOWN, "ko-KR", vars).body())
        .contains("「Linen shirt」")
        .contains("사유: 가격 오류");
  }
}
