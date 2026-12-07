package com.kovil.address.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.address.api.AddressDtos.CandidateView;
import com.kovil.address.api.AddressLang;
import com.kovil.address.api.AddressSearchPort;
import com.kovil.address.api.AddressSearchUnavailableException;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AddressSearchServiceTest {

  private static final CandidateView HIT = new CandidateView("r", "j", "06200", "1");

  private AddressSearchPort provider;
  private RateLimiter limiter;
  private AddressSearchService service;

  @BeforeEach
  void setUp() {
    provider = mock(AddressSearchPort.class);
    limiter = mock(RateLimiter.class);
    service = new AddressSearchService(provider, limiter);
  }

  @Test
  void mapsHitsAndCachesSameQuery() {
    when(provider.search(AddressLang.KO, "테헤란", 1, 10)).thenReturn(List.of(HIT));

    var first = service.search(7L, "테헤란", "ko", 1, 10);
    var second = service.search(7L, "테헤란", "KO", 1, 10);

    assertThat(first).hasSize(1);
    assertThat(first.get(0).zipCode()).isEqualTo("06200");
    assertThat(second).isEqualTo(first);
    verify(provider, times(1)).search(any(), anyString(), eq(1), eq(10));
  }

  @Test
  void rateLimitsPerUserBeforeCallingJuso() {
    when(provider.search(any(), anyString(), eq(1), eq(10))).thenReturn(List.of());

    service.search(7L, "테헤란", "KO", 1, 10);

    verify(limiter).consume("7", AddressSearchService.SEARCH_RULE);
  }

  @Test
  void invalidInputNeverReachesJuso() {
    assertThatThrownBy(() -> service.search(7L, "x", "KO", 1, 10)).isInstanceOf(ApiException.class);

    verify(provider, never()).search(any(), anyString(), eq(1), eq(10));
    verify(limiter, never()).consume(anyString(), any());
  }

  @Test
  void jusoOutageBecomesServiceUnavailable() {
    when(provider.search(any(), anyString(), eq(1), eq(10)))
        .thenThrow(new AddressSearchUnavailableException());

    assertThatThrownBy(() -> service.search(7L, "테헤란", "KO", 1, 10))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
              assertThat(e.code()).isEqualTo(AddressErrors.SEARCH_UNAVAILABLE);
            });
  }
}
