package com.kovil.system;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Actor;
import com.kovil.system.live.ConfigEpoch;
import com.kovil.system.ops.FeatureCheckService;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Flag reads (30 s cache, ADR-028) and DEVELOPER-driven writes that are audited. */
@Service
public class FeatureFlagService {

  static final Duration TTL = Duration.ofSeconds(30);
  private static final String UPDATED = "feature_flag.updated";
  private static final String TARGET_TYPE = "feature_flag";
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final FeatureFlagRepository repository;
  private final AuditWriter audit;
  private final FeatureCheckService featureChecks;
  private final LoadingCache<String, Optional<FeatureFlag>> cache;
  private final ConfigEpoch epoch;

  FeatureFlagService(
      FeatureFlagRepository repository,
      AuditWriter audit,
      FeatureCheckService featureChecks,
      ConfigEpoch epoch) {
    this.repository = repository;
    this.audit = audit;
    this.featureChecks = featureChecks;
    this.epoch = epoch;
    this.cache = Caffeine.newBuilder().expireAfterWrite(TTL).build(repository::find);
  }

  /** Cached lookup. A missing key is cached too, so unknown flags cost one query per TTL. */
  public Optional<FeatureFlag> find(String key) {
    return cache.get(key);
  }

  @Transactional(readOnly = true)
  public List<FeatureFlag> list() {
    return repository.findAll();
  }

  @Transactional
  public FeatureFlag save(Actor actor, FeatureFlag requested) {
    Optional<FeatureFlag> before = repository.find(requested.key());
    boolean enabling = requested.enabled() && before.map(f -> !f.enabled()).orElse(true);
    if (enabling) {
      featureChecks.requirePassed(requested.key());
    }
    repository.upsert(requested, actor.userId());
    epoch.bump(requested.key());
    cache.invalidate(requested.key());
    FeatureFlag saved = repository.find(requested.key()).orElseThrow();
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            UPDATED,
            TARGET_TYPE,
            requested.key(),
            null,
            before.map(FeatureFlagService::json).orElse(null),
            json(saved)));
    return saved;
  }

  private static String json(FeatureFlag flag) {
    return JSON.writeValueAsString(flag);
  }
}
