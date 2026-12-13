package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.JsonNode;

class IntegrationSetupTest {

  private static final String TOKEN = "step-up";
  private static final String JUSO_KEY = "integrations.juso.confm_key";
  private static final String KAKAO_ID = "integrations.kakao_login.client_id";
  private static final Actor DEV = new Actor(1L, Set.of(Role.DEVELOPER));
  private static final Actor ADMIN = new Actor(2L, Set.of(Role.ADMIN));

  private final SettingsRepository settings = mock(SettingsRepository.class);
  private final IntegrationSecrets secrets = mock(IntegrationSecrets.class);
  private final ChangeRequestService changes = mock(ChangeRequestService.class);
  private final SettingWriter writer = mock(SettingWriter.class);
  private final AuditWriter audit = mock(AuditWriter.class);
  private final StepUpVerifier stepUp = mock(StepUpVerifier.class);
  private final MockEnvironment env = new MockEnvironment();
  private final IntegrationSetup setup =
      new IntegrationSetup(
          new SettingRegistry(new MockEnvironment()),
          settings,
          secrets,
          changes,
          writer,
          audit,
          stepUp,
          env);

  @BeforeEach
  void stepUpPasses() {
    when(stepUp.consume(any(), eq(TOKEN))).thenReturn(true);
    when(settings.lockForUpdate(any()))
        .thenAnswer(
            inv -> {
              @SuppressWarnings("unchecked")
              java.util.Collection<String> arg = inv.getArgument(0);
              if (arg == null) {
                return Map.of();
              }
              List<String> keys = List.copyOf(arg);
              return Map.of(
                  keys.get(0), new Setting(keys.get(0), SettingJson.of(""), true, null, null));
            });
    when(secrets.isSecret(JUSO_KEY)).thenReturn(true);
    when(secrets.prepare(eq(JUSO_KEY), any()))
        .thenReturn(SettingJson.of(Map.of("envelope", "AAAA", "last4", "1234")));
  }

  @Test
  void adminCannotUseSetup() {
    assertThatThrownBy(() -> setup.save(ADMIN, "juso", "confm_key", value("k-1234"), TOKEN))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    verifyNoInteractions(writer, audit);
    verify(secrets, never()).apply(any(), any(), any(), any());
  }

  @Test
  void adminGetsForbiddenEvenForAnUnknownVendor() {
    assertThatThrownBy(() -> setup.save(ADMIN, "nope", "x", value("v"), TOKEN))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
  }

  @Test
  void envSuppliedValueIsReplacedOnlyThroughAChangeRequest() {
    env.setProperty("kovil.turnstile.secret-key", "0xENV");
    when(secrets.isSecret("integrations.turnstile.secret_key")).thenReturn(true);

    assertConflict(() -> setup.save(DEV, "turnstile", "secret_key", value("0x4AAA-1234"), TOKEN));
    verify(secrets, never()).apply(any(), any(), any(), any());
  }

  @Test
  void refusedSaveDoesNotSpendTheStepUpToken() {
    assertConflict(() -> setup.save(DEV, "toss", "mode", value("live"), TOKEN));

    verify(stepUp, never()).consume(any(), any());
  }

  @Test
  void stepUpIsRequired() {
    assertThatThrownBy(() -> setup.save(DEV, "juso", "confm_key", value("k-1234"), null))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.PRECONDITION_FAILED));
  }

  @Test
  void firstSecretSaveAppliesNowAndAuditsWithoutTheValue() {
    when(secrets.row(JUSO_KEY)).thenReturn(Optional.empty());

    IntegrationSetup.Saved saved = setup.save(DEV, "juso", "confm_key", value("k-1234"), TOKEN);

    assertThat(saved.key()).isEqualTo(JUSO_KEY);
    assertThat(saved.last4()).isEqualTo("1234");
    verify(secrets).apply(eq(DEV), eq(JUSO_KEY), any(), isNull());
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo(IntegrationSetup.INITIALIZED);
    assertThat(String.valueOf(event.getValue().after())).doesNotContain("k-1234");
  }

  @Test
  void aStoredSecretIsReplacedOnlyThroughAChangeRequest() {
    when(secrets.row(JUSO_KEY))
        .thenReturn(
            Optional.of(
                new IntegrationSecretRepository.Row(
                    JUSO_KEY, new byte[] {2}, "9999", Instant.EPOCH, null)));

    assertConflict(() -> setup.save(DEV, "juso", "confm_key", value("k-1234"), TOKEN));
    verify(secrets, never()).apply(any(), any(), any(), any());
  }

  @Test
  void payoutKeysNeverTakeTheSetupPath() {
    assertConflict(
        () -> setup.save(DEV, "toss", "payout_secret_key", value("test_sk_1234"), TOKEN));
  }

  @Test
  void blankTextFieldIsSetDirectly() {
    when(settings.find(KAKAO_ID))
        .thenReturn(Optional.of(new Setting(KAKAO_ID, SettingJson.of(""), true, null, null)));

    setup.save(DEV, "kakao_login", "client_id", value("abc123"), TOKEN);

    ArgumentCaptor<SettingWrite> write = ArgumentCaptor.forClass(SettingWrite.class);
    verify(writer).write(anyLong(), eq(Role.DEVELOPER), write.capture());
    assertThat(write.getValue().newStored().asString()).isEqualTo("abc123");
    assertThat(write.getValue().reason()).isEqualTo("integration_setup");
  }

  @Test
  void textFieldWithAValueNeedsAChangeRequest() {
    when(settings.lockForUpdate(any()))
        .thenReturn(
            Map.of(KAKAO_ID, new Setting(KAKAO_ID, SettingJson.of("old"), true, null, null)));

    assertConflict(() -> setup.save(DEV, "kakao_login", "client_id", value("abc123"), TOKEN));
    verifyNoInteractions(writer);
  }

  @Test
  void togglesAndModesNeedAChangeRequest() {
    assertConflict(() -> setup.save(DEV, "kakao_login", "enabled", SettingJson.of(true), TOKEN));
    assertConflict(() -> setup.save(DEV, "toss", "mode", value("live"), TOKEN));
  }

  @Test
  void pendingChangeBlocksSetup() {
    when(secrets.row(JUSO_KEY)).thenReturn(Optional.empty());
    when(changes.hasPending(JUSO_KEY)).thenReturn(true);

    assertConflict(() -> setup.save(DEV, "juso", "confm_key", value("k-1234"), TOKEN));
  }

  @Test
  void emptySecretIsRejected() {
    when(secrets.row(JUSO_KEY)).thenReturn(Optional.empty());
    when(secrets.prepare(eq(JUSO_KEY), any())).thenReturn(SettingJson.of(Map.of("cleared", true)));

    assertThatThrownBy(() -> setup.save(DEV, "juso", "confm_key", value(""), TOKEN))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
  }

  @Test
  void unknownVendorOrFieldIsNotFound() {
    assertThatThrownBy(() -> setup.save(DEV, "nope", "x", value("v"), TOKEN))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    assertThatThrownBy(() -> setup.save(DEV, "juso", "../toss.secret_key", value("v"), TOKEN))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  private void assertConflict(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
    assertThatThrownBy(call)
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
  }

  private static JsonNode value(String v) {
    return SettingJson.of(v);
  }
}
