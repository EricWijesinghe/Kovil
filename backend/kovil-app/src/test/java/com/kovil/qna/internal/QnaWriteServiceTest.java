package com.kovil.qna.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.qna.api.QnaDtos.QuestionStatus;
import com.kovil.qna.internal.QnaRepository.ProductRef;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class QnaWriteServiceTest {

  private static final long SELLER = 9L;
  private static final long ASKER = 42L;
  private static final UUID QUESTION = UUID.randomUUID();

  private QnaRepository repository;
  private NotifyApi notify;
  private QnaWriteService service;

  @BeforeEach
  void setUp() {
    repository = mock(QnaRepository.class);
    notify = mock(NotifyApi.class);
    service = new QnaWriteService(repository, mock(RateLimiter.class), notify);
  }

  @Test
  void sellerAnswerNotifiesAskerOnce() {
    when(repository.lockByPublicId(QUESTION)).thenReturn(Optional.of(row(QuestionStatus.OPEN)));
    when(repository.findByPublicId(QUESTION)).thenReturn(Optional.of(row(QuestionStatus.ANSWERED)));

    service.answer(SELLER, QUESTION, "Yes, true to size");

    verify(repository).setAnswer(7L, SELLER, "Yes, true to size");
    verify(notify)
        .enqueue(
            eq(ASKER),
            eq(NotifyCategory.SERVICE),
            eq(TemplateKey.QNA_ANSWERED),
            eq(Map.of("productTitle", "Tee")));
  }

  @Test
  void otherSellerGetsNotFoundAndNothingIsWritten() {
    when(repository.lockByPublicId(QUESTION)).thenReturn(Optional.of(row(QuestionStatus.OPEN)));

    assertThatThrownBy(() -> service.answer(SELLER + 1, QUESTION, "x"))
        .isInstanceOf(ApiException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.NOT_FOUND);
    verify(repository, never()).setAnswer(anyLong(), anyLong(), any());
    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }

  @Test
  void hiddenQuestionCannotBeAnswered() {
    when(repository.lockByPublicId(QUESTION)).thenReturn(Optional.of(row(QuestionStatus.HIDDEN)));

    assertThatThrownBy(() -> service.answer(SELLER, QUESTION, "x"))
        .isInstanceOf(ApiException.class);
    verify(repository, never()).setAnswer(anyLong(), anyLong(), any());
  }

  @Test
  void askResolvesProductAndInsertsForCaller() {
    UUID product = UUID.randomUUID();
    when(repository.findProduct(product)).thenReturn(Optional.of(new ProductRef(5L, SELLER)));
    when(repository.findByPublicId(any(UUID.class)))
        .thenReturn(Optional.of(row(QuestionStatus.OPEN)));

    service.ask(ASKER, product, new com.kovil.qna.api.QnaDtos.AskRequest("Size?", true));

    verify(repository).insert(any(UUID.class), eq(5L), eq(ASKER), eq(true), eq("Size?"));
  }

  @Test
  void unknownProductIsNotFound() {
    UUID product = UUID.randomUUID();
    when(repository.findProduct(product)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () -> service.ask(ASKER, product, new com.kovil.qna.api.QnaDtos.AskRequest("q", false)))
        .isInstanceOf(ApiException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.NOT_FOUND);
  }

  private static QnaRow row(QuestionStatus status) {
    return new QnaRow(
        7L,
        QUESTION,
        UUID.randomUUID(),
        "Tee",
        SELLER,
        ASKER,
        true,
        "Is it big?",
        status,
        null,
        null,
        Instant.now());
  }
}
