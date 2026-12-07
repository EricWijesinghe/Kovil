package com.kovil.shared.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class IdempotencyServiceTest {

  private static final long PRINCIPAL = 7L;
  private static final String KEY = "k-1";
  private static final String ENDPOINT = "POST /v1/orders";
  private static final String SCOPED = IdempotencyService.scopedKey(ENDPOINT, KEY);
  private static final String BODY = "{\"amount\":1000}";
  private static final StoredResponse OK = new StoredResponse(200, "{\"ok\":true}");

  private IdempotencyRepository repository;
  private IdempotencyService service;

  @BeforeEach
  void setUp() {
    repository = mock(IdempotencyRepository.class);
    service = new IdempotencyService(repository);
  }

  @Test
  void freshKeyRunsActionAndStoresResponse() {
    when(repository.tryStart(anyLong(), anyString(), anyString())).thenReturn(true);

    IdempotencyOutcome outcome = service.run(PRINCIPAL, ENDPOINT, KEY, BODY, () -> OK);

    assertThat(outcome.replayed()).isFalse();
    assertThat(outcome.response()).isEqualTo(OK);
    verify(repository).complete(PRINCIPAL, SCOPED, OK);
  }

  @Test
  void sameKeyAndBodyReplaysStoredResponseWithoutRunningAction() {
    when(repository.tryStart(anyLong(), anyString(), anyString())).thenReturn(false);
    when(repository.find(PRINCIPAL, SCOPED))
        .thenReturn(
            Optional.of(
                new IdempotencyRepository.Row(
                    IdempotencyService.sha256Hex(BODY), "DONE", 200, "{\"ok\":true}")));

    IdempotencyOutcome outcome = service.run(PRINCIPAL, ENDPOINT, KEY, BODY, () -> OK);

    assertThat(outcome.replayed()).isTrue();
    assertThat(outcome.response()).isEqualTo(OK);
    verify(repository, never())
        .complete(anyLong(), anyString(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void sameKeyDifferentBodyIsRejected() {
    when(repository.tryStart(anyLong(), anyString(), anyString())).thenReturn(false);
    when(repository.find(PRINCIPAL, SCOPED))
        .thenReturn(
            Optional.of(
                new IdempotencyRepository.Row(
                    IdempotencyService.sha256Hex("{\"amount\":2000}"), "DONE", 200, "{}")));

    assertThatThrownBy(() -> service.run(PRINCIPAL, ENDPOINT, KEY, BODY, () -> OK))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status().value()).isEqualTo(422);
              assertThat(e.code()).isEqualTo(ErrorCode.IDEMPOTENCY_KEY_REUSED);
            });
  }

  @Test
  void sameKeyWhileInProgressConflicts() {
    when(repository.tryStart(anyLong(), anyString(), anyString())).thenReturn(false);
    when(repository.find(PRINCIPAL, SCOPED))
        .thenReturn(
            Optional.of(
                new IdempotencyRepository.Row(
                    IdempotencyService.sha256Hex(BODY), "IN_PROGRESS", null, null)));

    assertThatThrownBy(() -> service.run(PRINCIPAL, ENDPOINT, KEY, BODY, () -> OK))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT);
              assertThat(e.code()).isEqualTo(ErrorCode.IDEMPOTENCY_IN_PROGRESS);
            });
  }

  @Test
  void failedActionReleasesClaimSoKeyCanRetry() {
    when(repository.tryStart(anyLong(), anyString(), anyString())).thenReturn(true);

    assertThatThrownBy(
            () ->
                service.run(
                    PRINCIPAL,
                    ENDPOINT,
                    KEY,
                    BODY,
                    () -> {
                      throw new IllegalStateException("boom");
                    }))
        .isInstanceOf(IllegalStateException.class);

    verify(repository).release(PRINCIPAL, SCOPED);
    verify(repository, never())
        .complete(anyLong(), anyString(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void blankKeyIsRejectedBeforeAnyStorage() {
    assertThatThrownBy(() -> service.run(PRINCIPAL, ENDPOINT, " ", BODY, () -> OK))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.BAD_REQUEST));
    verify(repository, never()).tryStart(anyLong(), anyString(), anyString());
  }

  @Test
  void sameKeyOnAnotherEndpointIsAFreshRequest() {
    assertThat(IdempotencyService.scopedKey("POST /v1/orders", KEY))
        .isNotEqualTo(IdempotencyService.scopedKey("POST /v1/payments/confirm", KEY));
    assertThat(IdempotencyService.scopedKey(ENDPOINT, KEY)).hasSize(64);
  }
}
