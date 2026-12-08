package com.kovil.penalties.internal;

import com.kovil.penalties.api.PenaltyApi;
import com.kovil.penalties.api.PenaltyDtos.StatusView;
import com.kovil.penalties.api.PenaltyDtos.WarningView;
import com.kovil.penalties.api.PenaltyKind;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
class PenaltyService implements PenaltyApi {

  private final PenaltyRepository repo;

  PenaltyService(PenaltyRepository repo) {
    this.repo = repo;
  }

  @Override
  public void recordWarning(long sellerId, PenaltyKind kind, String sourceRef, Instant issuedAt) {
    repo.insertWarning(sellerId, kind, sourceRef, issuedAt);
  }

  @Override
  public StatusView status(long sellerId, Instant now) {
    List<WarningView> oldestFirst = repo.warningsOldestFirst(sellerId);
    List<Instant> times = new ArrayList<>(oldestFirst.size());
    for (WarningView w : oldestFirst) {
      times.add(w.issuedAt());
    }
    PenaltyPolicy.Outcome outcome = PenaltyPolicy.evaluate(times, now);
    List<WarningView> newestFirst = new ArrayList<>(oldestFirst);
    Collections.reverse(newestFirst);
    return new StatusView(
        outcome.restricted(),
        outcome.restrictedUntil(),
        outcome.warningsTowardNext(),
        PenaltyPolicy.THRESHOLD,
        List.copyOf(newestFirst));
  }
}
