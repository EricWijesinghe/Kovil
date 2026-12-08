package com.kovil.system.api;

import com.kovil.system.ChangeRequest;
import com.kovil.system.Setting;
import com.kovil.system.registry.SettingJson;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Wire shapes for openapi SystemSetting, ChangeRequest and friends. */
final class AdminSystemDtos {

  private AdminSystemDtos() {}

  record SettingResponse(
      String key, JsonNode value, boolean critical, Instant updatedAt, UUID updatedBy) {

    static SettingResponse of(Setting s) {
      return new SettingResponse(s.key(), s.value(), s.critical(), s.updatedAt(), s.updatedBy());
    }
  }

  record SettingUpdate(JsonNode value) {}

  record ChangeRequestResponse(
      UUID id,
      String settingKey,
      JsonNode proposedValue,
      String status,
      Instant requestedAt,
      Instant applicableAt,
      Instant appliedAt) {

    /** Secret proposals carry an envelope; only the mask leaves the server. */
    static JsonNode shownValue(JsonNode proposed) {
      if (!proposed.has("envelope") && !proposed.has("cleared")) {
        return proposed;
      }
      return SettingJson.of(
          Map.of(
              "redacted", true,
              "cleared", proposed.has("cleared"),
              "last4", proposed.path("last4").asString("")));
    }

    static ChangeRequestResponse of(ChangeRequest c) {
      return new ChangeRequestResponse(
          c.id(),
          c.settingKey(),
          shownValue(c.proposedValue()),
          c.status(),
          c.requestedAt(),
          c.applicableAt(),
          c.appliedAt());
    }
  }

  record ChangeRequestCreate(String settingKey, JsonNode value) {}

  record ChangeRequestPage(List<ChangeRequestResponse> items, String nextCursor) {}
}
