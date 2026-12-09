package com.kovil.recs.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.recs.api.RecsDtos.RecoWeightsDto;
import com.kovil.shared.security.Actor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Reads and saves the admin-tuned home feed weights (A-24). Every change is audited. */
@Service
public class RecoWeightsService {

  static final String UPDATED = "reco_weights.updated";
  static final String TARGET_TYPE = "reco_weights";
  static final String TARGET_ID = "1";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final RecoWeightsRepository repo;
  private final AuditWriter audit;

  public RecoWeightsService(RecoWeightsRepository repo, AuditWriter audit) {
    this.repo = repo;
    this.audit = audit;
  }

  @Transactional(readOnly = true)
  public RecoWeightsDto current() {
    return toDto(repo.find().orElse(RecoWeights.DEFAULT));
  }

  /** Validates (400 on a bad weight set), stores the new weights and writes the audit row. */
  @Transactional
  public RecoWeightsDto update(Actor actor, RecoWeightsDto request) {
    RecoWeights next = fromDto(request).validated();
    RecoWeightsDto before = current();
    repo.save(next, actor.userId());
    RecoWeightsDto after = toDto(next);
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            UPDATED,
            TARGET_TYPE,
            TARGET_ID,
            null,
            JSON.writeValueAsString(before),
            JSON.writeValueAsString(after)));
    return after;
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
