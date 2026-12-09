package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A social ID token is accepted when its audience names any configured platform client. */
class IdTokenAudienceTest {

  private static final Set<String> CONFIGURED =
      Set.of("web-client", "ios-client", "android-client");

  @Test
  void anyConfiguredPlatformClientIsAccepted() {
    assertThat(IdTokenLogin.audienceMatches(List.of("ios-client"), CONFIGURED)).isTrue();
    assertThat(IdTokenLogin.audienceMatches(List.of("other", "android-client"), CONFIGURED))
        .isTrue();
  }

  @Test
  void unknownAudienceIsRejected() {
    assertThat(IdTokenLogin.audienceMatches(List.of("someone-else"), CONFIGURED)).isFalse();
  }

  @Test
  void missingAudienceOrNoConfiguredClientIsRejected() {
    assertThat(IdTokenLogin.audienceMatches(null, CONFIGURED)).isFalse();
    assertThat(IdTokenLogin.audienceMatches(List.of("ios-client"), Set.of())).isFalse();
  }
}
