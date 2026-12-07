package com.kovil.system.ops;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs registered self-tests and gates feature enablement on a passing feature_check row (ADR-028).
 */
@Service
public class FeatureCheckService {

  public static final String CHECK_REQUIRED = "FEATURE_CHECK_REQUIRED";
  private static final String RUN_ACTION = "feature_check.run";
  private static final String TARGET_TYPE = "feature_flag";
  private static final Logger LOG = LoggerFactory.getLogger(FeatureCheckService.class);

  private final FeatureCheckRepository checks;
  private final AuditWriter audit;
  private final Map<String, FeatureSelfTest> tests;

  FeatureCheckService(
      FeatureCheckRepository checks, AuditWriter audit, List<FeatureSelfTest> tests) {
    this.checks = checks;
    this.audit = audit;
    this.tests =
        tests.stream()
            .collect(Collectors.toUnmodifiableMap(FeatureSelfTest::key, Function.identity()));
  }

  /** Runs the self-test for key and records the outcome. A throwing test records ok=false. */
  @Transactional
  public FeatureCheckResult run(Actor actor, String key) {
    FeatureSelfTest test = tests.get(key);
    if (test == null) {
      throw ProblemException.notFound("no self-test registered for key");
    }
    boolean ok = runSafely(test);
    Instant ranAt = checks.insert(key, ok, actor.userId());
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            RUN_ACTION,
            TARGET_TYPE,
            key,
            null,
            null,
            Boolean.toString(ok)));
    return new FeatureCheckResult(key, ok, ranAt);
  }

  /** Throws 409 unless an ok=true feature_check row exists for key. */
  public void requirePassed(String key) {
    if (!checks.hasPassed(key)) {
      throw new ProblemException(
          HttpStatus.CONFLICT,
          CHECK_REQUIRED,
          "run a passing self-test before enabling this feature");
    }
  }

  private static boolean runSafely(FeatureSelfTest test) {
    try {
      return test.run();
    } catch (RuntimeException e) {
      LOG.warn("feature self-test {} threw {}", test.key(), e.getClass().getSimpleName());
      return false;
    }
  }
}
