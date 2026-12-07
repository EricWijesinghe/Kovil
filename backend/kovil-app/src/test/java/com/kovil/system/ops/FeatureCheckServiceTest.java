package com.kovil.system.ops;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FeatureCheckServiceTest {

  private static final String KEY = "ai.claude.enabled";
  private static final Actor DEV = new Actor(1L, Set.of(Role.DEVELOPER));

  private final FeatureCheckRepository repository = mock(FeatureCheckRepository.class);
  private final AuditWriter audit = mock(AuditWriter.class);

  @Test
  void enablingIsRefusedWithoutAPassingSelfTest() {
    when(repository.hasPassed(KEY)).thenReturn(false);
    FeatureCheckService service = new FeatureCheckService(repository, audit, List.of());

    assertThatThrownBy(() -> service.requirePassed(KEY))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e ->
                assertThat(e.getBody().getProperties())
                    .containsEntry("code", FeatureCheckService.CHECK_REQUIRED));
  }

  @Test
  void enablingIsAllowedOnceAnOkRowExists() {
    when(repository.hasPassed(KEY)).thenReturn(true);
    FeatureCheckService service = new FeatureCheckService(repository, audit, List.of());

    service.requirePassed(KEY);
  }

  @Test
  void runRecordsTheOutcomeOfTheRegisteredTest() {
    when(repository.insert(anyString(), anyBoolean(), anyLong())).thenReturn(Instant.EPOCH);
    FeatureSelfTest passing = test(KEY, true);
    FeatureCheckService service = new FeatureCheckService(repository, audit, List.of(passing));

    FeatureCheckResult result = service.run(DEV, KEY);

    assertThat(result.ok()).isTrue();
    assertThat(result.ranAt()).isEqualTo(Instant.EPOCH);
  }

  @Test
  void throwingTestIsRecordedAsFailure() {
    when(repository.insert(anyString(), anyBoolean(), anyLong())).thenReturn(Instant.EPOCH);
    FeatureSelfTest broken =
        new FeatureSelfTest() {
          @Override
          public String key() {
            return KEY;
          }

          @Override
          public boolean run() {
            throw new IllegalStateException("vendor down");
          }
        };
    FeatureCheckService service = new FeatureCheckService(repository, audit, List.of(broken));

    assertThat(service.run(DEV, KEY).ok()).isFalse();
  }

  @Test
  void runWithoutRegisteredTestIsNotFound() {
    FeatureCheckService service = new FeatureCheckService(repository, audit, List.of());

    assertThatThrownBy(() -> service.run(DEV, KEY)).isInstanceOf(ProblemException.class);
  }

  private static FeatureSelfTest test(String key, boolean outcome) {
    return new FeatureSelfTest() {
      @Override
      public String key() {
        return key;
      }

      @Override
      public boolean run() {
        return outcome;
      }
    };
  }
}
