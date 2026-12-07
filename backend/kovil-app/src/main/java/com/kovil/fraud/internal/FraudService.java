package com.kovil.fraud.internal;

import com.kovil.fraud.api.FraudAction;
import com.kovil.fraud.api.FraudDtos.AssessRequest;
import com.kovil.fraud.api.FraudDtos.AssessmentView;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.web.ApiException;
import com.kovil.system.SettingsService;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Scores one paid order and opens a review item when the action is not ALLOW. Idempotent per order.
 */
@Service
public class FraudService {

  /** Signal codes behind the fraud.rule.<signal>.* settings (enabled, threshold, weight). */
  private static final List<String> SIGNALS =
      List.of(
          "velocity_high",
          "velocity_elevated",
          "device_reuse_high",
          "device_reuse_elevated",
          "ip_reuse_high",
          "new_account_high_value",
          "geo_mismatch",
          "coupon_abuse");

  private static final Pattern HASH = Pattern.compile("[0-9a-f]{64}");
  private static final Pattern COUNTRY = Pattern.compile("[A-Z]{2}");

  private final FraudRepository repo;

  private final SettingsService settings;

  public FraudService(FraudRepository repo, SettingsService settings) {
    this.repo = repo;
    this.settings = settings;
  }

  /** fraud.rule.* settings, resolved per assessment so an admin change applies without restart. */
  private RiskRules.Thresholds thresholds() {
    Set<String> disabled = new HashSet<>();
    for (String signal : SIGNALS) {
      if (!settings.resolveBool("fraud.rule." + signal + ".enabled")) {
        disabled.add(signal);
      }
    }
    Map<String, Double> weights = new HashMap<>();
    for (String signal : SIGNALS) {
      weights.put(signal, settings.resolveDecimal("fraud.rule." + signal + ".weight"));
    }
    return new RiskRules.Thresholds(
        (int) settings.resolveLong("fraud.rule.velocity_high.threshold"),
        (int) settings.resolveLong("fraud.rule.velocity_elevated.threshold"),
        (int) settings.resolveLong("fraud.rule.device_reuse_high.threshold"),
        (int) settings.resolveLong("fraud.rule.device_reuse_elevated.threshold"),
        (int) settings.resolveLong("fraud.rule.ip_reuse_high.threshold"),
        Set.copyOf(disabled),
        weights,
        (int) settings.resolveLong("fraud.review_score"),
        (int) settings.resolveLong("fraud.block_score"));
  }

  @Transactional
  public AssessmentView assess(AssessRequest req) {
    validate(req);
    OrderRow order =
        repo.orderRow(req.orderId())
            .orElseThrow(() -> ProblemException.notFound("order not found"));
    var existing = repo.assessmentByOrder(req.orderId());
    if (existing.isPresent()) {
      return existing.get();
    }
    RiskResult result = RiskRules.score(facts(order, req), thresholds());
    repo.insertSignal(
        req.orderId(),
        order.buyerId(),
        req.deviceHash(),
        req.ipHash(),
        req.ipCountry(),
        req.billingCountry());
    return persist(order, result);
  }

  private AssessmentView persist(OrderRow order, RiskResult result) {
    UUID id = UUID.randomUUID();
    if (repo.insertAssessment(id, order.orderId(), order.buyerId(), result) == 0) {
      return repo.assessmentByOrder(order.orderId())
          .orElseThrow(() -> ProblemException.notFound("assessment"));
    }
    if (result.action() != FraudAction.ALLOW) {
      repo.insertReview(UUID.randomUUID(), id);
    }
    return new AssessmentView(
        id, order.orderId(), result.score(), result.action(), result.signals(), Instant.now());
  }

  private RiskFacts facts(OrderRow order, AssessRequest req) {
    return new RiskFacts(
        order.totalKrw(),
        order.accountAgeDays(),
        order.ordersLastHour(),
        repo.countOtherBuyersByDevice(req.deviceHash(), order.buyerId()),
        repo.countOtherBuyersByIp(req.ipHash(), order.buyerId()),
        geoDiffers(req.ipCountry(), req.billingCountry()),
        order.couponUses30d());
  }

  private static boolean geoDiffers(String ipCountry, String billingCountry) {
    return ipCountry != null && billingCountry != null && !ipCountry.equals(billingCountry);
  }

  private static void validate(AssessRequest req) {
    if (req.orderId() == null
        || req.deviceHash() == null
        || !HASH.matcher(req.deviceHash()).matches()
        || req.ipHash() == null
        || !HASH.matcher(req.ipHash()).matches()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "orderId and SHA-256 hashes are required");
    }
    if ((req.ipCountry() != null && !COUNTRY.matcher(req.ipCountry()).matches())
        || (req.billingCountry() != null && !COUNTRY.matcher(req.billingCountry()).matches())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "country must be ISO 3166 alpha-2");
    }
  }
}
