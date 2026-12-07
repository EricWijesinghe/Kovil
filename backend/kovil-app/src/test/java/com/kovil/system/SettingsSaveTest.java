package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.system.SettingSaveResult.Outcome;
import com.kovil.system.registry.SettingCatalog;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import com.kovil.system.registry.SettingSpec;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.JsonNode;

/** Save-path behaviour with repositories mocked: all-or-nothing, critical queueing, step-up. */
class SettingsSaveTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final Actor DEVELOPER = new Actor(1L, Set.of(Role.DEVELOPER));
  private static final Actor ADMIN = new Actor(2L, Set.of(Role.ADMIN));
  private static final String REFUND = "refund.staffLimitKrw";

  private final SettingsRepository settings = mock(SettingsRepository.class);
  private final SettingHistoryRepository history = mock(SettingHistoryRepository.class);
  private final ChangeRequestService changes = mock(ChangeRequestService.class);
  private final SettingWriter writer = mock(SettingWriter.class);
  private final SettingRegistry registry =
      new SettingRegistry(SettingCatalog.ALL, new MockEnvironment());
  private final SettingChangePlanner planner = new SettingChangePlanner(registry);
  private final SettingRules rules = new SettingRules(registry, planner);
  private boolean stepUpOk;
  private SettingsService service;

  @BeforeEach
  void setUp() {
    stepUpOk = true;
    service =
        new SettingsService(
            settings,
            history,
            changes,
            writer,
            registry,
            planner,
            rules,
            (actor, token) -> stepUpOk);
    Map<String, Setting> rows = new HashMap<>();
    for (SettingSpec spec : registry.all()) {
      rows.put(
          spec.key(), new Setting(spec.key(), spec.defaultValue(), spec.critical(), NOW, null));
    }
    when(settings.lockForUpdate(anyCollection())).thenReturn(rows);
  }

  private void stored(String key, JsonNode value) {
    Map<String, Setting> rows = new HashMap<>();
    for (SettingSpec spec : registry.all()) {
      rows.put(
          spec.key(), new Setting(spec.key(), spec.defaultValue(), spec.critical(), NOW, null));
    }
    rows.put(key, new Setting(key, value, false, NOW, null));
    when(settings.lockForUpdate(anyCollection())).thenReturn(rows);
  }

  private SettingSaveResult save(Actor actor, Map<String, JsonNode> changes, boolean dryRun) {
    return service.save(actor, null, new SettingSave(changes, "test", dryRun), null);
  }

  @Test
  void groupSaveIsAllOrNothing() {
    Map<String, JsonNode> batch =
        Map.of("fx.max_age_hours", SettingJson.of(48), "fx.spread_bps", SettingJson.of(5000));

    assertThatThrownBy(() -> save(DEVELOPER, batch, false))
        .isInstanceOf(ProblemException.class)
        .satisfies(
            e ->
                assertThat(((ProblemException) e).getStatusCode())
                    .isEqualTo(HttpStatus.BAD_REQUEST));
    verify(writer, never()).write(anyLong(), any(), any());
    verifyNoInteractions(changes);
  }

  @Test
  void criticalKeyIsQueuedAsChangeRequestNotWritten() {
    ChangeRequest cr =
        new ChangeRequest(
            UUID.randomUUID(),
            "payments.enabled",
            SettingJson.of(false),
            "PENDING",
            NOW,
            NOW,
            null);
    when(changes.enqueue(any(), eq("payments.enabled"), any(), isNull())).thenReturn(cr);

    SettingSaveResult result =
        save(DEVELOPER, Map.of("payments.enabled", SettingJson.of(false)), false);

    assertThat(result.changes().getFirst().outcome()).isEqualTo(Outcome.REQUESTED);
    verify(writer, never()).write(anyLong(), any(), any());
  }

  @Test
  void criticalWithoutStepUpIsRefusedWithNoRequestRow() {
    stepUpOk = false;
    assertThatThrownBy(
            () -> save(DEVELOPER, Map.of("payments.enabled", SettingJson.of(false)), false))
        .satisfies(
            e ->
                assertThat(((ProblemException) e).getStatusCode())
                    .isEqualTo(HttpStatus.PRECONDITION_FAILED));
    verifyNoInteractions(changes);
  }

  @Test
  void adminCannotChangeCriticalKey() {
    assertThatThrownBy(() -> save(ADMIN, Map.of("payments.enabled", SettingJson.of(false)), false))
        .satisfies(
            e ->
                assertThat(((ProblemException) e).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    verifyNoInteractions(changes);
  }

  @Test
  void dangerousNonCriticalChangeNeedsStepUp() {
    Map<String, JsonNode> raise = Map.of(REFUND, SettingJson.of(60_000));
    stepUpOk = false;
    assertThatThrownBy(() -> save(ADMIN, raise, false))
        .satisfies(
            e ->
                assertThat(((ProblemException) e).getStatusCode())
                    .isEqualTo(HttpStatus.PRECONDITION_FAILED));
    verify(writer, never()).write(anyLong(), any(), any());

    stepUpOk = true;
    SettingSaveResult result = save(ADMIN, raise, false);
    assertThat(result.changes().getFirst().outcome()).isEqualTo(Outcome.APPLIED);
    verify(writer).write(eq(2L), eq(Role.ADMIN), any());
  }

  @Test
  void safeNonCriticalChangeAppliesWithoutStepUp() {
    stored(REFUND, SettingJson.of(60_000));
    stepUpOk = false;
    SettingSaveResult result = save(ADMIN, Map.of(REFUND, SettingJson.of(40_000)), false);
    assertThat(result.changes().getFirst().outcome()).isEqualTo(Outcome.APPLIED);
  }

  @Test
  void dryRunPreviewsAndWritesNothing() {
    stepUpOk = false;
    SettingSaveResult result =
        save(DEVELOPER, Map.of("payments.enabled", SettingJson.of(false)), true);
    assertThat(result.dryRun()).isTrue();
    assertThat(result.changes().getFirst().outcome()).isEqualTo(Outcome.PREVIEW);
    verifyNoInteractions(changes);
    verify(writer, never()).write(anyLong(), any(), any());
  }

  @Test
  void rollbackWritesNewVersionFromOldValue() {
    stored(REFUND, SettingJson.of(40_000));
    when(history.find(eq(REFUND), eq(1)))
        .thenReturn(
            Optional.of(
                new SettingHistory(
                    REFUND, 1, null, SettingJson.of(50_000), 2L, "ADMIN", "backfill", null, NOW)));

    SettingSaveResult result = service.rollback(ADMIN, REFUND, 1, null);

    assertThat(result.changes().getFirst().newValue().asInt()).isEqualTo(50_000);
    verify(writer).write(eq(2L), eq(Role.ADMIN), any());
  }

  @Test
  void unknownKeyIsNotFound() {
    assertThatThrownBy(() -> save(DEVELOPER, Map.of("no.such.key", SettingJson.of(1)), false))
        .satisfies(
            e ->
                assertThat(((ProblemException) e).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
  }
}
