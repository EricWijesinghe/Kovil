package com.kovil.notice.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notice.api.NoticeDtos;
import com.kovil.notice.api.NoticeDtos.NewNotice;
import com.kovil.notify.api.InboxApi;
import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.InboxPost;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.shared.web.ApiException;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NoticeServiceTest {

  private final NoticeRepository repo = mock(NoticeRepository.class);
  private final InboxApi inbox = mock(InboxApi.class);
  private final NotifyApi notify = mock(NotifyApi.class);
  private final TranslationApi translation = mock(TranslationApi.class);
  private final NoticeService service = new NoticeService(repo, inbox, notify, translation);

  @Test
  void sellerNoticeReachesEverySellerInboxAndNotifyChannel() {
    when(repo.sellerRecipients()).thenReturn(List.of(3L, 4L));

    service.publish(1L, new NewNotice("SELLER", "Fee change", "New fee from May", true));

    verify(inbox).post(new InboxPost(3L, InboxKind.NOTICE, "Fee change", "New fee from May", null));
    verify(inbox).post(new InboxPost(4L, InboxKind.NOTICE, "Fee change", "New fee from May", null));
    verify(notify)
        .enqueue(
            3L, NotifyCategory.SERVICE, TemplateKey.SELLER_NOTICE, Map.of("title", "Fee change"));
    verify(notify)
        .enqueue(
            4L, NotifyCategory.SERVICE, TemplateKey.SELLER_NOTICE, Map.of("title", "Fee change"));
  }

  @Test
  void consumerNoticeWithoutInAppSkipsTheInboxAndNeverNotifiesSellers() {
    when(repo.consumerRecipients()).thenReturn(List.of(9L));

    service.publish(1L, new NewNotice("CONSUMER", "Hours", "Closed Monday", false));

    verify(inbox, never()).post(any());
    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
    verify(repo, never()).sellerRecipients();
  }

  @Test
  void inboxBodyIsCappedAt1000Characters() {
    when(repo.consumerRecipients()).thenReturn(List.of(9L));
    String body = "x".repeat(1500);

    service.publish(1L, new NewNotice("CONSUMER", "Long", body, true));

    verify(inbox).post(new InboxPost(9L, InboxKind.NOTICE, "Long", "x".repeat(1000), null));
  }

  @Test
  void translatePreviewReturnsTranslatedTextAndMapsUnsupportedLocaleTo422() {
    when(translation.translate("Hello", "ko"))
        .thenReturn(new TranslationResult("안녕", Outcome.TRANSLATED));
    assertThat(service.translatePreview("Hello", "ko")).isEqualTo("안녕");

    when(translation.translate("Hello", "vi"))
        .thenThrow(new TranslationInputException("unsupported"));
    assertThatThrownBy(() -> service.translatePreview("Hello", "vi"))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("Unsupported locale");
  }

  @Test
  void audienceOutsideTheTwoKnownValuesIsRejected() {
    assertThat(NoticeDtos.checkedAudience("SELLER")).isEqualTo("SELLER");
    assertThatThrownBy(() -> NoticeDtos.checkedAudience("ALL")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> NoticeDtos.checkedAudience(null)).isInstanceOf(ApiException.class);
  }
}
