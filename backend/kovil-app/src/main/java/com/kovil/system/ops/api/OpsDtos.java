package com.kovil.system.ops.api;

import com.kovil.system.ops.ConfirmData;
import com.kovil.system.ops.FeatureCheckResult;
import com.kovil.system.ops.OpsSettings;
import com.kovil.system.ops.OpsWriteResult;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Wire shapes for the ops console API. */
final class OpsDtos {

  private OpsDtos() {}

  record PreviewRequest(String key, JsonNode value) {}

  record WriteRequest(JsonNode value, boolean confirm) {}

  record ConfirmResponse(
      String key,
      JsonNode oldValue,
      JsonNode newValue,
      boolean critical,
      String dangerDirection,
      boolean dangerous,
      boolean killSwitch,
      boolean requiresChangeRequest,
      boolean requiresStepUp,
      Long installsBelowFloor) {

    static ConfirmResponse of(ConfirmData d) {
      return new ConfirmResponse(
          d.key(),
          d.oldValue(),
          d.newValue(),
          d.critical(),
          d.dangerDirection().name(),
          d.dangerous(),
          d.killSwitch(),
          d.requiresChangeRequest(),
          d.requiresStepUp(),
          d.installsBelowFloor());
    }
  }

  record WriteResponse(String outcome, String key, UUID changeRequestId) {

    static WriteResponse of(OpsWriteResult r) {
      return new WriteResponse(r.outcome(), r.key(), r.changeRequestId());
    }
  }

  record CheckResponse(String key, boolean ok, Instant ranAt) {

    static CheckResponse of(FeatureCheckResult r) {
      return new CheckResponse(r.key(), r.ok(), r.ranAt());
    }
  }

  /** Public, no-auth view. Clients render the banner and force-update screen from this. */
  record PublicOpsView(
      Map<String, Object> maintenance,
      boolean readOnly,
      List<String> disabledFeatures,
      Map<String, String> minVersions,
      String forceUpdateMode) {

    static PublicOpsView of(OpsSettings s) {
      return new PublicOpsView(
          Map.of("on", s.maintenanceOn(), "message", s.maintenanceMessage()),
          s.readOnly(),
          List.copyOf(s.disabledFeatures()),
          s.minVersions(),
          s.hardUpdate() ? "hard" : "soft");
    }
  }

  record VersionResponse(String platform, String status, String floor, String mode) {}
}
