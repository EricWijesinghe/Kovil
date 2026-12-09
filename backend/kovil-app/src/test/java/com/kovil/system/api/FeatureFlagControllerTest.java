package com.kovil.system.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.error.ProblemException;
import com.kovil.system.FeatureFlag;
import com.kovil.system.FeatureFlagService;
import com.kovil.system.api.AdminFlagDtos.FlagUpdate;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

class FeatureFlagControllerTest {

  private final FeatureFlagService service = mock(FeatureFlagService.class);
  private final FeatureFlagController controller = new FeatureFlagController(service);
  private final Authentication caller =
      new UsernamePasswordAuthenticationToken(
          "1", null, AuthorityUtils.createAuthorityList("ROLE_DEVELOPER"));

  @Test
  void validUpdateSavesAsActorAndReturnsRow() {
    FeatureFlag saved =
        new FeatureFlag(
            "promo.sample_flag", true, 50, List.of(), List.of(), false, Instant.EPOCH, null);
    when(service.save(any(), any())).thenReturn(saved);

    AdminFlagDtos.FlagResponse out =
        controller.update(caller, "promo.sample_flag", update(50, List.of()));

    assertThat(out.rolloutPct()).isEqualTo(50);
    verify(service).save(any(), any());
  }

  @Test
  void keyWithoutDotIsRejected() {
    assertThatThrownBy(() -> controller.update(caller, "payments", update(10, List.of())))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void rolloutAboveHundredIsRejected() {
    assertThatThrownBy(() -> controller.update(caller, "promo.x", update(101, List.of())))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void unknownRoleIsRejected() {
    assertThatThrownBy(() -> controller.update(caller, "promo.x", update(10, List.of("GOD"))))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void nullTargetListIsRejected() {
    FlagUpdate body = new FlagUpdate(true, 10, null, List.of(), false);

    assertThatThrownBy(() -> controller.update(caller, "promo.x", body))
        .isInstanceOf(ProblemException.class);
  }

  private static FlagUpdate update(int pct, List<String> roles) {
    return new FlagUpdate(true, pct, roles, List.of(), false);
  }
}
