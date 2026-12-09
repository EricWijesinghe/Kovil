package com.kovil.system.api;

import com.kovil.system.fx.FxQuote;
import com.kovil.system.fx.FxRateService;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public display rates: { "rates": { "USD": "1408.123456" } }, KRW per one unit. Display only. */
@RestController
@RequestMapping("/v1/fx")
class FxRatesController {

  private static final CacheControl PUBLIC_5M =
      CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic();

  private final FxRateService rates;
  private final Clock clock;

  FxRatesController(FxRateService rates, Clock clock) {
    this.rates = rates;
    this.clock = clock;
  }

  @GetMapping("/rates")
  @PreAuthorize("permitAll()")
  ResponseEntity<FxRatesBody> rates() {
    Map<String, String> out = new LinkedHashMap<>();
    for (FxQuote q : rates.current(clock.instant()).values()) {
      out.put(q.currency(), q.krwPerUnit().toPlainString());
    }
    return ResponseEntity.ok().cacheControl(PUBLIC_5M).body(new FxRatesBody(out));
  }

  record FxRatesBody(Map<String, String> rates) {}
}
