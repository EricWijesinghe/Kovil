package com.kovil.system.fx;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class FxQuoteResolverTest {

  private static final Instant NOW = Instant.parse("2026-12-09T03:00:00Z");
  private static final LocalDate TODAY = LocalDate.of(2026, 12, 9);
  private static final long MAX_AGE = 96;

  @Test
  void convertsUnitsPerKrwToKrwPerUnitMicro() {
    // 1 KRW = 0.00071 USD, so one USD is about 1408.4507 KRW: 1408450704 micro units
    assertThat(FxQuoteResolver.krwPerUnitMicro(new BigDecimal("0.00071")))
        .isEqualTo(1_408_450_704L);
  }

  @Test
  void rejectsZeroRateInsteadOfDividingByIt() {
    assertThatThrownBy(() -> FxQuoteResolver.krwPerUnitMicro(BigDecimal.ZERO))
        .isInstanceOf(ArithmeticException.class);
  }

  @Test
  void freshFeedRateWinsOverFallback() {
    List<FxFeedRow> feed = List.of(new FxFeedRow("USD", 1_400_000_000L, TODAY));
    Map<String, BigDecimal> fallback = Map.of("USD", new BigDecimal("1300"));

    FxQuote usd = FxQuoteResolver.resolve(feed, fallback, NOW, MAX_AGE).get("USD");

    assertThat(usd.source()).isEqualTo(FxQuoteResolver.SOURCE_FEED);
    assertThat(usd.krwPerUnit()).isEqualByComparingTo("1400");
    assertThat(usd.asOf()).isEqualTo(TODAY);
  }

  @Test
  void staleFeedRateFallsBackToAdminRate() {
    List<FxFeedRow> feed = List.of(new FxFeedRow("USD", 1_400_000_000L, LocalDate.of(2026, 12, 1)));
    Map<String, BigDecimal> fallback = Map.of("USD", new BigDecimal("1300"));

    FxQuote usd = FxQuoteResolver.resolve(feed, fallback, NOW, MAX_AGE).get("USD");

    assertThat(usd.source()).isEqualTo(FxQuoteResolver.SOURCE_FALLBACK);
    assertThat(usd.krwPerUnit()).isEqualByComparingTo("1300");
    assertThat(usd.asOf()).isNull();
  }

  @Test
  void nonPositiveFallbackIsIgnored() {
    Map<String, FxQuote> quotes =
        FxQuoteResolver.resolve(List.of(), Map.of("JPY", BigDecimal.ZERO), NOW, MAX_AGE);

    assertThat(quotes).isEmpty();
  }

  @Test
  void fallbackParsesNumbersAndStringsAndSkipsBadEntries() throws Exception {
    JsonNode json = new ObjectMapper().readTree("{\"USD\":\"1390.5\",\"JPY\":9.1,\"EUR\":\"x\"}");

    Map<String, BigDecimal> parsed = FxRateService.fallbackRates(json);

    assertThat(parsed).containsOnlyKeys("USD", "JPY");
    assertThat(parsed.get("USD")).isEqualByComparingTo("1390.5");
  }
}
