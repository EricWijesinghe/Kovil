package com.kovil.recs.internal;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Singleton {@code reco_weights} row (id = 1). */
@Repository
class RecoWeightsRepository {

  private final JdbcClient jdbc;

  RecoWeightsRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<RecoWeights> find() {
    return jdbc.sql(
            "SELECT preference, season, recency, popularity, explore_every, new_exposure_days"
                + " FROM reco_weights WHERE id = 1")
        .query(
            (rs, n) ->
                new RecoWeights(
                    rs.getDouble("preference"),
                    rs.getDouble("season"),
                    rs.getDouble("recency"),
                    rs.getDouble("popularity"),
                    rs.getInt("explore_every"),
                    rs.getInt("new_exposure_days")))
        .optional();
  }

  void save(RecoWeights w, long actorId) {
    jdbc.sql(
            "UPDATE reco_weights SET preference = :p, season = :s, recency = :r, popularity = :o,"
                + " explore_every = :e, new_exposure_days = :d, updated_by = :by, updated_at = now()"
                + " WHERE id = 1")
        .param("p", w.preference())
        .param("s", w.season())
        .param("r", w.recency())
        .param("o", w.popularity())
        .param("e", w.exploreEvery())
        .param("d", w.newExposureDays())
        .param("by", actorId)
        .update();
  }
}
