package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.seller.api.SellerApproved;
import com.kovil.seller.api.SellerRejected;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerDecisionNotificationsTest {

  /** Fake provider: records what would be queued, never sends. */
  private static final class FakeNotifyApi implements NotifyApi {
    final List<Long> recipients = new ArrayList<>();
    final List<TemplateKey> keys = new ArrayList<>();

    @Override
    public boolean enqueue(
        long userId, NotifyCategory category, TemplateKey key, Map<String, String> vars) {
      assertThat(category).isEqualTo(NotifyCategory.SERVICE);
      recipients.add(userId);
      keys.add(key);
      return true;
    }
  }

  @Test
  void approvalQueuesApprovalNoticeToTheApplicant() {
    FakeNotifyApi fake = new FakeNotifyApi();

    new SellerDecisionNotifications(fake).onApproved(new SellerApproved(UUID.randomUUID(), 7L));

    assertThat(fake.recipients).containsExactly(7L);
    assertThat(fake.keys).containsExactly(TemplateKey.SELLER_APPROVED);
  }

  @Test
  void rejectionQueuesRejectionNoticeToTheApplicant() {
    FakeNotifyApi fake = new FakeNotifyApi();

    new SellerDecisionNotifications(fake).onRejected(new SellerRejected(UUID.randomUUID(), 9L));

    assertThat(fake.recipients).containsExactly(9L);
    assertThat(fake.keys).containsExactly(TemplateKey.SELLER_REJECTED);
  }

  @Test
  void decisionTemplatesRenderInEnglishAndKorean() {
    for (TemplateKey key : List.of(TemplateKey.SELLER_APPROVED, TemplateKey.SELLER_REJECTED)) {
      assertThat(TemplateCatalog.render(key, "en-US", Map.of()).title()).isNotBlank();
      assertThat(TemplateCatalog.render(key, "ko-KR", Map.of()).body()).isNotBlank();
    }
  }
}
