package com.kovil.system.fx;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Picks the rate shown per currency: a fresh feed rate wins, a stale or missing feed rate falls
 * back to the admin rate. Pure, so the rule is testable without a database.
 */
final class FxQuoteResolver {

  static final BigDecimal MICRO = BigDecimal.valueOf(1_000_000L);
  static final String SOURCE_FEED = "FEED";
  static final String SOURCE_FALLBACK = "FALLBACK";
  private static final ZoneId MARKET_ZONE = ZoneId.of("Asia/Seoul");

  private FxQuoteResolver() {}

  /** Units of the currency per 1 KRW, as the feed reports it, to KRW per unit times 1e6. */
  static long krwPerUnitMicro(BigDecimal unitsPerKrw) {
    return MICRO.divide(unitsPerKrw, 0, RoundingMode.HALF_UP).longValueExact();
  }

  static Map<String, FxQuote> resolve(
      List<FxFeedRow> feed, Map<String, BigDecimal> fallback, Instant now, long maxAgeHours) {
    Map<String, FxQuote> out = new LinkedHashMap<>();
    for (Map.Entry<String, BigDecimal> e : fallback.entrySet()) {
      if (e.getValue().signum() > 0) {
        out.put(e.getKey(), new FxQuote(e.getKey(), e.getValue(), null, SOURCE_FALLBACK));
      }
    }
    for (FxFeedRow row : feed) {
      if (isFresh(row.asOf(), now, maxAgeHours)) {
        BigDecimal krw = BigDecimal.valueOf(row.rateMicro()).divide(MICRO, 6, RoundingMode.HALF_UP);
        out.put(row.currency(), new FxQuote(row.currency(), krw, row.asOf(), SOURCE_FEED));
      }
    }
    return out;
  }

  private static boolean isFresh(LocalDate asOf, Instant now, long maxAgeHours) {
    long ageHours = ChronoUnit.HOURS.between(asOf.atStartOfDay(MARKET_ZONE).toInstant(), now);
    return ageHours <= maxAgeHours;
  }
}
