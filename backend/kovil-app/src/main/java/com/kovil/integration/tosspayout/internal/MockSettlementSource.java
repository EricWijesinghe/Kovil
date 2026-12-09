package com.kovil.integration.tosspayout.internal;

import com.kovil.settlement.api.SettlementSource;
import com.kovil.shared.config.NonProdAdapters;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Local stand-in: no provider report, so reconciliation is skipped instead of faking a match. */
@Component
@ConditionalOnProperty(name = "kovil.payout.provider", havingValue = "mock", matchIfMissing = true)
class MockSettlementSource implements SettlementSource {

  MockSettlementSource(Environment environment) {
    NonProdAdapters.refuseInProd(environment, "mock settlement source");
  }

  @Override
  public Optional<List<SoldLine>> soldOn(LocalDate day) {
    return Optional.empty();
  }
}
