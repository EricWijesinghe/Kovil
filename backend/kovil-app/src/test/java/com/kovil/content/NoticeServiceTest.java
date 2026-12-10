package com.kovil.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.content.api.NoticeDtos.NoticeRequest;
import com.kovil.content.api.NoticeDtos.TranslationPreview;
import com.kovil.integration.solapi.api.SolapiAlimtalkStatus;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationResult;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

class NoticeServiceTest {

  private static final Actor ADMIN = new Actor(2L, Set.of(Role.ADMIN));

  private final NoticeRepository notices = mock(NoticeRepository.class);
  private final TranslationApi translation = mock(TranslationApi.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final RateLimiter rateLimiter = mock(RateLimiter.class);
  private final SolapiAlimtalkStatus alimtalk = mock(SolapiAlimtalkStatus.class);
  private final NoticeService service =
      new NoticeService(notices, translation, audit, rateLimiter, alimtalk);

  @Test
  void publishStoresTrimmedKoreanTextAndAudits() {
    NoticeRequest request = new NoticeRequest("CONSUMER", " 설 연휴 배송 안내 ", "본문", true);

    service.publish(ADMIN, request);

    verify(notices).insert(any(), eq("CONSUMER"), eq("설 연휴 배송 안내"), eq("본문"), eq(true), eq(2L));
    verify(audit, atLeastOnce()).append(any());
  }

  @Test
  void alimtalkIsDormantWhenSolapiIsNotConfigured() {
    service.publish(ADMIN, new NoticeRequest("CONSUMER", "제목", "본문", false));

    ArgumentCaptor<AuditEvent> captured = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit, atLeastOnce()).append(captured.capture());
    assertThat(captured.getAllValues())
        .anySatisfy(
            e -> {
              assertThat(e.action()).isEqualTo("content.notice.alimtalk");
              assertThat(e.after()).isEqualTo("{\"state\":\"DORMANT\"}");
            });
  }

  @Test
  void configuredAlimtalkStillSendsNothingWithoutARecipientSource() {
    when(alimtalk.configured()).thenReturn(true);

    service.publish(ADMIN, new NoticeRequest("CONSUMER", "제목", "본문", false));

    ArgumentCaptor<AuditEvent> captured = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit, atLeastOnce()).append(captured.capture());
    assertThat(captured.getAllValues())
        .anySatisfy(
            e -> assertThat(e.after()).isEqualTo("{\"state\":\"CONFIGURED_NO_RECIPIENT_SOURCE\"}"));
  }

  @Test
  void previewReturnsTranslationAndFlagsFallback() {
    when(translation.translate("Hello", "vi"))
        .thenReturn(new TranslationResult("Xin chào", TranslationResult.Outcome.TRANSLATED));
    when(translation.translate("Hello", "ja"))
        .thenReturn(new TranslationResult("Hello", TranslationResult.Outcome.FALLBACK_ORIGINAL));

    assertThat(service.preview(ADMIN, "Hello", "vi"))
        .isEqualTo(new TranslationPreview("Xin chào", false));
    assertThat(service.preview(ADMIN, "Hello", "ja"))
        .isEqualTo(new TranslationPreview("Hello", true));
  }

  @Test
  void previewRejectsKoreanAndUnknownLocales() {
    assertThatThrownBy(() -> service.preview(ADMIN, "안녕", "ko")).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.preview(ADMIN, "Hi", "xx")).isInstanceOf(ApiException.class);
  }

  @Test
  void listClampsLimit() {
    service.list("SELLER", 500);
    verify(notices).list(eq("SELLER"), eq(100));
  }

  @Test
  void customerNoticeMissingOrNotConsumerIsNotFound() {
    UUID id = UUID.randomUUID();
    when(notices.consumerNotice(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.consumerNotice(id))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  @Test
  void customerListClampsTheLimit() {
    service.consumerNotices(500);

    verify(notices).consumerNotices(100);
  }
}
