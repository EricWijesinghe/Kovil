package com.kovil.shared.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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

class IdempotencyServiceEdgeCaseTest {

  private static final long PRINCIPAL = 7L;
  private static final String ENDPOINT = "POST /v1/orders";
  private static final String BODY = "{\"amount\":1000}";
  private static final StoredResponse OK = new StoredResponse(200, "{\"ok\":true}");
  private static final String EMPTY_SHA256 =
      "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

  private IdempotencyRepository repository;
  private IdempotencyService service;

  @BeforeEach
  void setUp() {
    repository = mock(IdempotencyRepository.class);
    service = new IdempotencyService(repository);
  }

  @Test
  void claimStoresScopedKeyAndSha256OfBody() {
    when(repository.tryStart(anyLong(), anyString(), anyString())).thenReturn(true);

    service.run(PRINCIPAL, ENDPOINT, "k-1", BODY, () -> OK);

    verify(repository)
        .tryStart(
            PRINCIPAL,
            IdempotencyService.scopedKey(ENDPOINT, "k-1"),
            IdempotencyService.sha256Hex(BODY));
  }

  @Test
  void keyOfExactlyMaxLengthIsAccepted() {
    String key = "k".repeat(255);
    when(repository.tryStart(anyLong(), anyString(), anyString())).thenReturn(true);

    IdempotencyOutcome outcome = service.run(PRINCIPAL, ENDPOINT, key, BODY, () -> OK);

    assertThat(outcome.replayed()).isFalse();
    verify(repository).tryStart(anyLong(), anyString(), anyString());
  }

  @Test
  void keyLongerThanMaxLengthIsRejectedBeforeStorage() {
    String key = "k".repeat(256);

    assertThatThrownBy(() -> service.run(PRINCIPAL, ENDPOINT, key, BODY, () -> OK))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.BAD_REQUEST);
              assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED);
            });
    verify(repository, never()).tryStart(anyLong(), anyString(), anyString());
  }

  @Test
  void missingKeyIsRejectedBeforeStorage() {
    assertThatThrownBy(() -> service.run(PRINCIPAL, ENDPOINT, null, BODY, () -> OK))
        .isInstanceOf(ApiException.class);
    verify(repository, never()).tryStart(anyLong(), anyString(), anyString());
  }

  @Test
  void claimLostWithNoVisibleRowIsReportedInProgress() {
    when(repository.tryStart(anyLong(), anyString(), anyString())).thenReturn(false);
    when(repository.find(anyLong(), anyString())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.run(PRINCIPAL, ENDPOINT, "k-1", BODY, () -> OK))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT);
              assertThat(e.code()).isEqualTo(ErrorCode.IDEMPOTENCY_IN_PROGRESS);
            });
  }

  @Test
  void sameKeyFromAnotherPrincipalIsAnIndependentRequest() {
    long otherPrincipal = 8L;
    when(repository.tryStart(eq(otherPrincipal), anyString(), anyString())).thenReturn(true);

    IdempotencyOutcome outcome = service.run(otherPrincipal, ENDPOINT, "k-1", BODY, () -> OK);

    assertThat(outcome.replayed()).isFalse();
    verify(repository).complete(otherPrincipal, IdempotencyService.scopedKey(ENDPOINT, "k-1"), OK);
  }

  @Test
  void sha256HexMatchesKnownDigestOfEmptyInput() {
    assertThat(IdempotencyService.sha256Hex("")).isEqualTo(EMPTY_SHA256);
  }
}
