package com.kovil.system.fx;

import com.kovil.shared.scheduling.HeartbeatJob;
import com.kovil.system.SettingsService;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

/**
 * Refreshes the daily display rates when fx.source is set. A failed fetch keeps the stored rows and
 * the admin fallback, and never throws into the scheduler or checkout.
 */
@Component
class FxRateRefreshJob {

  private static final Logger LOG = LoggerFactory.getLogger(FxRateRefreshJob.class);
  static final String SOURCE_FRANKFURTER = "frankfurter";

  private final SettingsService settings;
  private final FrankfurterClient client;
  private final FxRateRepository repo;

  FxRateRefreshJob(SettingsService settings, FrankfurterClient client, FxRateRepository repo) {
    this.settings = settings;
    this.client = client;
    this.repo = repo;
  }

  @HeartbeatJob("fx-rate-refresh")
  @Scheduled(cron = "${kovil.fx.refresh-cron:0 40 9 * * *}", zone = "Asia/Seoul")
  public int refresh() {
    if (!SOURCE_FRANKFURTER.equals(settings.resolveText("fx.source"))) {
      return 0;
    }
    try {
      FrankfurterClient.Latest latest = client.fetchKrwBase();
      if (latest == null || latest.date() == null || latest.rates() == null) {
        return 0;
      }
      return storeSupported(latest);
    } catch (RestClientException ex) {
      LOG.warn("fx rate refresh failed: {}", ex.getClass().getSimpleName());
      return 0;
    }
  }

  private int storeSupported(FrankfurterClient.Latest latest) {
    int stored = 0;
    for (String currency : FxCurrencies.SUPPORTED) {
      BigDecimal unitsPerKrw = latest.rates().get(currency);
      if (unitsPerKrw != null && unitsPerKrw.signum() > 0) {
        repo.upsert(currency, FxQuoteResolver.krwPerUnitMicro(unitsPerKrw), latest.date());
        stored++;
      }
    }
    return stored;
  }
}
