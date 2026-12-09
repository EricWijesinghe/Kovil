package com.kovil.notice.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.notice.api.NoticeAudience;
import com.kovil.notice.api.NoticeDtos.NewNotice;
import com.kovil.notice.api.NoticeDtos.TranslationPreview;
import com.kovil.notice.api.NoticeDtos.TranslationRequest;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import com.kovil.user.api.UserAccounts;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NoticeServiceTest {

  private static final Actor ADMIN = new Actor(9L, Set.of(Role.ADMIN));

  private final NoticeRepository repo = mock(NoticeRepository.class);
  private final TranslationApi translation = mock(TranslationApi.class);
  private final NotifyApi notify = mock(NotifyApi.class);
  private final UserAccounts accounts = mock(UserAccounts.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final NoticeService service =
      new NoticeService(repo, translation, notify, accounts, audit);

  @Test
  void consumerNoticeStoresEnglishTranslationAndAudits() {
    when(translation.translate("Shipping", "en"))
        .thenReturn(new TranslationResult("Shipping notice", Outcome.TRANSLATED));
    when(translation.translate("Body", "en"))
        .thenReturn(new TranslationResult("Body text", Outcome.TRANSLATED));

    service.publish(ADMIN, new NewNotice(NoticeAudience.CONSUMER, "Shipping", "Body"));

    verify(repo)
        .insert(
            any(),
            eq(NoticeAudience.CONSUMER),
            eq("Shipping"),
            eq("Body"),
            eq("Shipping notice"),
            eq("Body text"),
            eq(9L));
    verify(audit).append(any(AuditEvent.class));
    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }

  @Test
  void vendorFallbackStoresNoEnglishCopy() {
    when(translation.translate(any(), eq("en")))
        .thenReturn(new TranslationResult("Shipping", Outcome.FALLBACK_ORIGINAL));

    service.publish(ADMIN, new NewNotice(NoticeAudience.CONSUMER, "Shipping", "Body"));

    verify(repo)
        .insert(
            any(),
            eq(NoticeAudience.CONSUMER),
            eq("Shipping"),
            eq("Body"),
            eq(null),
            eq(null),
            eq(9L));
  }

  @Test
  void rejectedTranslationInputIsTreatedAsUntranslated() {
    when(translation.translate(any(), eq("en")))
        .thenThrow(new TranslationInputException("too long"));

    service.publish(ADMIN, new NewNotice(NoticeAudience.CONSUMER, "Shipping", "Body"));

    verify(repo)
        .insert(
            any(),
            eq(NoticeAudience.CONSUMER),
            eq("Shipping"),
            eq("Body"),
            eq(null),
            eq(null),
            eq(9L));
  }

  @Test
  void sellerNoticeIsNotTranslatedAndReachesEverySeller() {
    when(accounts.idsHolding(Role.SELLER)).thenReturn(List.of(21L, 22L));

    service.publish(ADMIN, new NewNotice(NoticeAudience.SELLER, "Fee change", "Body"));

    verify(translation, never()).translate(any(), any());
    verify(repo)
        .insert(
            any(),
            eq(NoticeAudience.SELLER),
            eq("Fee change"),
            eq("Body"),
            eq(null),
            eq(null),
            eq(9L));
    verify(notify)
        .enqueue(
            eq(21L),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.SELLER_NOTICE),
            eq(Map.of("title", "Fee change")));
    verify(notify)
        .enqueue(eq(22L), eq(NotifyCategory.SERVICE), eq(TemplateKey.SELLER_NOTICE), any());
  }

  @Test
  void previewReportsWhetherBothFieldsTranslated() {
    when(translation.translate("Title", "en"))
        .thenReturn(new TranslationResult("Title EN", Outcome.TRANSLATED));
    when(translation.translate("Body", "en"))
        .thenReturn(new TranslationResult("Body", Outcome.FALLBACK_ORIGINAL));

    TranslationPreview preview = service.preview(new TranslationRequest("Title", "Body"));

    assertThat(preview).isEqualTo(new TranslationPreview("Title EN", "Body", false));
  }
}
