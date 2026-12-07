package com.kovil.supportassist.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.supportassist.api.SupportAssistDtos.Answer;
import com.kovil.supportassist.api.SupportAssistDtos.AskRequest;
import com.kovil.supportassist.api.SupportAssistDtos.OrderStatusLine;
import com.kovil.supportassist.internal.FaqRepository.FaqPage;
import com.kovil.system.api.FeatureFlags;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SupportAssistServiceTest {

  private static final Actor CUSTOMER = new Actor(1L, EnumSet.of(Role.CUSTOMER));
  private static final FaqPage REFUND =
      new FaqPage("faq-refund", "Refund policy", "Refunds take 3 business days.");

  private FeatureFlags flags;
  private ConsentService consent;
  private FaqRepository faqs;
  private OrderStatusRepository orders;
  private TicketRepository tickets;
  private SupportAssistService service;

  @BeforeEach
  void setUp() {
    flags = mock(FeatureFlags.class);
    consent = mock(ConsentService.class);
    faqs = mock(FaqRepository.class);
    orders = mock(OrderStatusRepository.class);
    tickets = mock(TicketRepository.class);
    when(flags.isEnabled(anyString(), any())).thenReturn(true);
    service =
        new SupportAssistService(flags, consent, faqs, orders, tickets, mock(AiSupportModel.class));
  }

  @Test
  void rejectsWhenFlagOff() {
    when(flags.isEnabled(anyString(), any())).thenReturn(false);

    assertThatThrownBy(() -> service.ask(CUSTOMER, ask("refund policy")))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.FEATURE_DISABLED);
  }

  @Test
  void rejectsBeforeConsent() {
    doThrow(
            new ApiException(
                org.springframework.http.HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "consent"))
        .when(consent)
        .requireConsent(1L);

    assertThatThrownBy(() -> service.ask(CUSTOMER, ask("refund policy")))
        .isInstanceOf(ApiException.class);
    verify(faqs, org.mockito.Mockito.never()).published(anyString(), anyInt());
  }

  @Test
  void orderQuestionReadsOnlyCallerOrders() {
    when(orders.recentForBuyer(1L, 3))
        .thenReturn(List.of(new OrderStatusLine("KV-1", "SHIPPED", 19_000L)));

    Answer answer = service.ask(CUSTOMER, ask("where is my order"));

    assertThat(answer.intent()).isEqualTo("ORDER_STATUS");
    assertThat(answer.orders()).hasSize(1);
    verify(orders).recentForBuyer(eq(1L), eq(3));
  }

  @Test
  void faqMatchAnswersWithSource() {
    when(faqs.published(eq("ko"), anyInt())).thenReturn(List.of(REFUND));

    Answer answer = service.ask(CUSTOMER, ask("refund policy"));

    assertThat(answer.intent()).isEqualTo("FAQ");
    assertThat(answer.sources()).extracting("slug").containsExactly("faq-refund");
    assertThat(answer.ticketId()).isNull();
  }

  @Test
  void unsureHandsOffWithRedactedTicket() {
    when(faqs.published(anyString(), anyInt())).thenReturn(List.of(REFUND));

    Answer answer = service.ask(CUSTOMER, ask("gift wrap colour, call 010-1234-5678 pls"));

    assertThat(answer.intent()).isEqualTo("HANDOFF");
    assertThat(answer.ticketId()).isNotNull();
    ArgumentCaptor<String> summary = ArgumentCaptor.forClass(String.class);
    verify(tickets).insert(any(UUID.class), eq(1L), summary.capture());
    assertThat(summary.getValue()).doesNotContain("1234-5678").contains("[PHONE]");
  }

  @Test
  void rejectsBlankMessageAndUnknownLocale() {
    assertThatThrownBy(() -> service.ask(CUSTOMER, ask("  "))).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.ask(CUSTOMER, new AskRequest("hi", "fr")))
        .isInstanceOf(ApiException.class);
  }

  private static AskRequest ask(String message) {
    return new AskRequest(message, "ko");
  }
}
