package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.registry.SettingCatalog;
import com.kovil.system.registry.SettingRegistry;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;

/** Generic writes to a fee-managed key need the same fresh step-up as the fee endpoint. */
class SettingsFeeStepUpTest {

  private static final String KEY = "fees.pg.tossContractRateBp";
  private static final Actor ADMIN = new Actor(2L, Set.of(Role.ADMIN));

  private final StepUpVerifier stepUp = mock(StepUpVerifier.class);
  private final SettingRegistry registry =
      new SettingRegistry(SettingCatalog.ALL, new MockEnvironment());
  private final SettingsService service =
      new SettingsService(
          mock(SettingsRepository.class),
          mock(SettingHistoryRepository.class),
          mock(ChangeRequestService.class),
          mock(SettingWriter.class),
          registry,
          new SettingChangePlanner(registry),
          new SettingRules(registry, new SettingChangePlanner(registry)),
          stepUp);

  @Test
  void feeKeyWithoutStepUpIsRefusedAs412() {
    when(stepUp.consume(any(), anyString())).thenReturn(false);

    assertThatThrownBy(() -> service.requireFeeStepUp(ADMIN, KEY, "stale"))
        .isInstanceOf(ProblemException.class)
        .satisfies(
            e ->
                assertThat(((ProblemException) e).getStatusCode())
                    .isEqualTo(HttpStatus.PRECONDITION_FAILED));
  }

  @Test
  void feeKeyWithFreshStepUpPasses() {
    when(stepUp.consume(any(), anyString())).thenReturn(true);

    assertThatCode(() -> service.requireFeeStepUp(ADMIN, KEY, "fresh")).doesNotThrowAnyException();
  }

  @Test
  void nonFeeKeyNeverConsumesStepUp() {
    service.requireFeeStepUp(ADMIN, "store.name", null);

    verify(stepUp, never()).consume(any(), any());
  }
}
