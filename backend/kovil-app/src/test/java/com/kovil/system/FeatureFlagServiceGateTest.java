package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.system.live.ConfigEpoch;
import com.kovil.system.ops.FeatureCheckService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** ADR-028 gate: enabling needs a passing self-test; disabling is never gated. */
class FeatureFlagServiceGateTest {

  private static final String KEY = "ai.claude.enabled";
  private static final Actor DEV = new Actor(1L, Set.of(Role.DEVELOPER));

  private final FeatureFlagRepository repository = mock(FeatureFlagRepository.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final FeatureCheckService checks = mock(FeatureCheckService.class);
  private final ConfigEpoch epoch = mock(ConfigEpoch.class);
  private final FeatureFlagService service =
      new FeatureFlagService(repository, audit, checks, epoch);

  @Test
  void enablingIsRefusedWithoutSelfTest() {
    when(repository.find(KEY)).thenReturn(Optional.of(flag(false)));
    doThrow(ProblemException.conflict(FeatureCheckService.CHECK_REQUIRED, "no check"))
        .when(checks)
        .requirePassed(KEY);

    assertThatThrownBy(() -> service.save(DEV, flag(true))).isInstanceOf(ProblemException.class);
    verify(repository, never()).upsert(any(), anyLong());
  }

  @Test
  void disablingIsAlwaysAllowedWithoutSelfTest() {
    when(repository.find(KEY))
        .thenReturn(Optional.of(flag(true)))
        .thenReturn(Optional.of(flag(false)));

    service.save(DEV, flag(false));

    verify(checks, never()).requirePassed(anyString());
    verify(repository).upsert(any(), anyLong());
  }

  private static FeatureFlag flag(boolean enabled) {
    return new FeatureFlag(KEY, enabled, 100, List.of(), List.of(), false, Instant.EPOCH, null);
  }
}
