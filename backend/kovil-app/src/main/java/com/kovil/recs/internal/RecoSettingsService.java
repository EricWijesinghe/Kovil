package com.kovil.recs.internal;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.recs.api.RecoSettingsDtos.Settings;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads and changes the singleton recommendation settings. Every change is audited. */
@Service
public class RecoSettingsService {

  static final int MIN_NEW_PRODUCT_DAYS = 1;
  static final int MAX_NEW_PRODUCT_DAYS = 30;
  static final int MAX_SAME_SELLER_CONSECUTIVE = 5;
  static final BigDecimal MIN_POPULARITY_CAP = new BigDecimal("0.5");

  private final RecoSettingsRepository repo;
  private final AuditWriter audit;
  private final Clock clock;

  RecoSettingsService(RecoSettingsRepository repo, AuditWriter audit, Clock clock) {
    this.repo = repo;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public Settings current() {
    return repo.load();
  }

  @Transactional
  public Settings update(Actor actor, Settings next) {
    Settings checked = validate(next);
    repo.save(checked, actor.userId(), clock.instant());
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            "RECO_SETTINGS_UPDATED",
            "reco_settings",
            "1",
            null,
            null,
            "{\"sum\":\"1\"}"));
    return checked;
  }

  /** Rounds to three decimals, then checks ranges and that the four weights sum to exactly 1. */
  static Settings validate(Settings s) {
    Settings r =
        new Settings(
            unit(s.wPreference()),
            unit(s.wSeason()),
            unit(s.wNewest()),
            unit(s.wPopularity()),
            unit(s.exploreRatio()),
            s.newProductDays(),
            s.sameSellerConsecutive(),
            unit(s.popularityCapPct()));
    BigDecimal sum =
        r.wPreference().add(r.wSeason()).add(r.wNewest()).add(r.wPopularity());
    if (sum.compareTo(BigDecimal.ONE) != 0) {
      throw invalid("Weights must sum to 1.000");
    }
    if (r.newProductDays() < MIN_NEW_PRODUCT_DAYS || r.newProductDays() > MAX_NEW_PRODUCT_DAYS) {
      throw invalid("New product exposure must be 1 to 30 days");
    }
    if (r.sameSellerConsecutive() < 1 || r.sameSellerConsecutive() > MAX_SAME_SELLER_CONSECUTIVE) {
      throw invalid("Same-seller run must be 1 to 5");
    }
    if (r.popularityCapPct().compareTo(MIN_POPULARITY_CAP) < 0) {
      throw invalid("Popularity cap must be at least 0.500");
    }
    return r;
  }

  private static BigDecimal unit(BigDecimal value) {
    if (value == null || value.signum() < 0 || value.compareTo(BigDecimal.ONE) > 0) {
      throw invalid("Values must be between 0 and 1");
    }
    return value.setScale(3, RoundingMode.HALF_EVEN);
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ErrorCode.VALIDATION_FAILED, detail);
  }
}
