package com.kovil.settlement.api;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * External settlement report for one sale day (Toss 정산 조회). Empty means no real provider is
 * configured, so reconciliation is skipped rather than reporting false breaks.
 */
public interface SettlementSource {

  Optional<List<SoldLine>> soldOn(LocalDate day);

  record SoldLine(String paymentKey, long amountKrw) {}
}
