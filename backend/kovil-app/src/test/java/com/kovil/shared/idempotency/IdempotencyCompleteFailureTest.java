package com.kovil.shared.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

/**
 * M3: the money action has already run when complete() fails. The claim must not be released (a
 * retry would repeat the money action), and the real result must reach the caller.
 */
class IdempotencyCompleteFailureTest {

  private static final long PRINCIPAL = 7L;
  private static final String ENDPOINT = "/orders";
  private static final StoredResponse OK = new StoredResponse(201, "{\"ok\":true}");

  private IdempotencyRepository repository;
  private IdempotencyService service;

  @BeforeEach
  void setUp() {
    repository = mock(IdempotencyRepository.class);
    service = new IdempotencyService(repository);
    when(repository.tryStart(eq(PRINCIPAL), anyString(), anyString())).thenReturn(true);
  }

  @Test
  void resultReturnedAndClaimKeptWhenCompleteKeepsFailing() {
    doThrow(new DataAccessResourceFailureException("db down"))
        .when(repository)
        .complete(anyLong(), anyString(), any());

    IdempotencyOutcome outcome = service.run(PRINCIPAL, ENDPOINT, "k-1", "{}", () -> OK);

    assertThat(outcome.response()).isEqualTo(OK);
    assertThat(outcome.replayed()).isFalse();
    verify(repository, times(3)).complete(anyLong(), anyString(), any());
    verify(repository, never()).release(anyLong(), anyString());
  }

  @Test
  void transientCompleteFailureIsRetried() {
    doThrow(new DataAccessResourceFailureException("blip"))
        .doNothing()
        .when(repository)
        .complete(anyLong(), anyString(), any());

    service.run(PRINCIPAL, ENDPOINT, "k-2", "{}", () -> OK);

    verify(repository, times(2)).complete(anyLong(), anyString(), any());
    verify(repository, never()).release(anyLong(), anyString());
  }
}
