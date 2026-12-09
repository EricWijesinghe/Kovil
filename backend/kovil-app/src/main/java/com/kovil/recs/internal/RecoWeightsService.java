package com.kovil.recs.internal;

import com.kovil.recs.api.RecsDtos.RecoWeightsDto;
import com.kovil.shared.security.Actor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads and saves the admin-tuned home feed weights (A-24). */
@Service
public class RecoWeightsService {

  private final RecoWeightsRepository repo;

  public RecoWeightsService(RecoWeightsRepository repo) {
    this.repo = repo;
  }

  @Transactional(readOnly = true)
  public RecoWeightsDto current() {
    return toDto(repo.find().orElse(RecoWeights.DEFAULT));
  }

  /** Validates (400 on a bad weight set) and stores the new weights. */
  @Transactional
  public RecoWeightsDto update(Actor actor, RecoWeightsDto request) {
    RecoWeights next = fromDto(request).validated();
    repo.save(next, actor.userId());
    return toDto(next);
  }

  private static RecoWeightsDto toDto(RecoWeights w) {
    return new RecoWeightsDto(
        w.preference(),
        w.season(),
        w.recency(),
        w.popularity(),
        w.exploreEvery(),
        w.newExposureDays());
  }

  private static RecoWeights fromDto(RecoWeightsDto d) {
    return new RecoWeights(
        d.preference(),
        d.season(),
        d.recency(),
        d.popularity(),
        d.exploreEvery(),
        d.newExposureDays());
  }
}
