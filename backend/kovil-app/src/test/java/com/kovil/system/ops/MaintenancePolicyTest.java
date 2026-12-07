package com.kovil.system.ops;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.security.Role;
import com.kovil.system.ops.MaintenancePolicy.Block;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class MaintenancePolicyTest {

  private static final String IOS = "customer_ios";

  @Test
  void maintenanceBlocksAnonymousAndNonAllowedRoles() {
    OpsSettings on = settings(Map.of(OpsKeys.MAINTENANCE_ON, json("true")));

    assertThat(MaintenancePolicy.decide(on, Set.of(), "GET", null, null))
        .isEqualTo(Block.MAINTENANCE);
    assertThat(MaintenancePolicy.decide(on, Set.of(Role.CUSTOMER), "GET", null, null))
        .isEqualTo(Block.MAINTENANCE);
  }

  @Test
  void maintenanceLetsAllowedRolesThrough() {
    OpsSettings on =
        settings(
            Map.of(
                OpsKeys.MAINTENANCE_ON, json("true"),
                OpsKeys.MAINTENANCE_ALLOW_ROLES, json("[\"ADMIN\"]")));

    assertThat(MaintenancePolicy.decide(on, Set.of(Role.ADMIN), "POST", null, null))
        .isEqualTo(Block.NONE);
    assertThat(MaintenancePolicy.decide(on, Set.of(Role.DEVELOPER), "GET", null, null))
        .isEqualTo(Block.NONE);
    assertThat(MaintenancePolicy.decide(on, Set.of(Role.SELLER), "GET", null, null))
        .isEqualTo(Block.MAINTENANCE);
  }

  @Test
  void developerIsAlwaysAllowedEvenIfRemovedFromAllowRoles() {
    OpsSettings on =
        settings(
            Map.of(
                OpsKeys.MAINTENANCE_ON, json("true"),
                OpsKeys.MAINTENANCE_ALLOW_ROLES, json("[]")));

    assertThat(MaintenancePolicy.decide(on, Set.of(Role.DEVELOPER), "GET", null, null))
        .isEqualTo(Block.NONE);
  }

  @Test
  void readOnlyBlocksWritesExceptForDeveloper() {
    OpsSettings ro = settings(Map.of(OpsKeys.READ_ONLY_MODE, json("true")));

    assertThat(MaintenancePolicy.decide(ro, Set.of(Role.CUSTOMER), "GET", null, null))
        .isEqualTo(Block.NONE);
    assertThat(MaintenancePolicy.decide(ro, Set.of(Role.CUSTOMER), "POST", null, null))
        .isEqualTo(Block.READ_ONLY);
    assertThat(MaintenancePolicy.decide(ro, Set.of(Role.DEVELOPER), "POST", null, null))
        .isEqualTo(Block.NONE);
  }

  @Test
  void hardFloorRejectsOldClientsAndSoftFloorDoesNot() {
    Map<String, JsonNode> hard =
        Map.of(
            OpsKeys.MIN_VERSION_PREFIX + IOS,
            json("\"2.0.0\""),
            OpsKeys.FORCE_UPDATE_MODE,
            json("\"hard\""));
    OpsSettings hardSettings = settings(hard);
    OpsSettings softSettings =
        settings(Map.of(OpsKeys.MIN_VERSION_PREFIX + IOS, json("\"2.0.0\"")));

    assertThat(MaintenancePolicy.decide(hardSettings, Set.of(), "GET", IOS, "1.9.9"))
        .isEqualTo(Block.UPDATE_REQUIRED);
    assertThat(MaintenancePolicy.decide(hardSettings, Set.of(), "GET", IOS, "2.0.0"))
        .isEqualTo(Block.NONE);
    assertThat(MaintenancePolicy.decide(softSettings, Set.of(), "GET", IOS, "1.9.9"))
        .isEqualTo(Block.NONE);
  }

  @Test
  void missingVersionOnKnownPlatformIsBelowFloor() {
    OpsSettings hardSettings =
        settings(
            Map.of(
                OpsKeys.MIN_VERSION_PREFIX + IOS,
                json("\"2.0.0\""),
                OpsKeys.FORCE_UPDATE_MODE,
                json("\"hard\"")));

    assertThat(MaintenancePolicy.decide(hardSettings, Set.of(), "GET", IOS, ""))
        .isEqualTo(Block.UPDATE_REQUIRED);
  }

  static OpsSettings settings(Map<String, JsonNode> values) {
    return OpsSettings.from(values);
  }

  static JsonNode json(String raw) {
    return JsonMapper.shared().readTree(raw);
  }
}
