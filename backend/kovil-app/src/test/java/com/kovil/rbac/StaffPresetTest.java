package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StaffPresetTest {

  @Test
  void presetReplacesStaffGrantsButKeepsOtherRoles() {
    Set<String> result =
        StaffPreset.effective(
            Optional.of(StaffPreset.CS),
            List.of("order:read", "product:review"),
            List.of("finance:access"));

    assertThat(result)
        .containsExactlyInAnyOrder(
            "admin:support:read", "chat:escalation:read", "admin:return:read", "finance:access");
  }

  @Test
  void noPresetKeepsFullStaffGrants() {
    Set<String> result = StaffPreset.effective(Optional.empty(), List.of("order:read"), List.of());

    assertThat(result).containsExactly("order:read");
  }

  @Test
  void presetsNeverHoldOwnerOnlyOrCriticalPermissions() {
    for (StaffPreset preset : StaffPreset.values()) {
      assertThat(preset.permissions())
          .doesNotContain(
              "seller:kyc:review", "setting:critical:write", "role:grant", "audit:read");
    }
  }

  @Test
  void parseTreatsBlankAsNoPresetAndRejectsUnknown() {
    assertThat(StaffPreset.parse(null)).isEmpty();
    assertThat(StaffPreset.parse(" ")).isEmpty();
    assertThat(StaffPreset.parse("REVIEW")).contains(StaffPreset.REVIEW);
    assertThatThrownBy(() -> StaffPreset.parse("OWNER"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
