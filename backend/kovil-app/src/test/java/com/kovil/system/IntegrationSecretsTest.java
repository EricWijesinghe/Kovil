package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.crypto.LocalKeyEncryptionKeyProvider;
import com.kovil.shared.crypto.SecretSealer;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.system.live.ConfigEpoch;
import com.kovil.system.live.ConfigStreamHub;
import com.kovil.system.live.Epoch;
import com.kovil.system.registry.SettingJson;
import com.kovil.system.registry.SettingRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.JsonNode;

class IntegrationSecretsTest {

  private static final String JUSO = "integrations.juso.confm_key";
  private static final String TOSS = "integrations.toss.secret_key";
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-08T00:00:00Z"), ZoneOffset.UTC);

  private final FieldCipher cipher = new FieldCipher(() -> new SecretKeySpec(new byte[32], "AES"));
  private final SecretSealer sealer =
      new SecretSealer(
          new LocalKeyEncryptionKeyProvider(
              Base64.getEncoder().encodeToString(new byte[32]), "", null),
          cipher);
  private final IntegrationSecretRepository rows = mock(IntegrationSecretRepository.class);
  private final SettingsRepository settings = mock(SettingsRepository.class);
  private final IntegrationSecrets secrets =
      new IntegrationSecrets(
          sealer,
          rows,
          mock(ConfigEpoch.class),
          new SettingRegistry(new MockEnvironment()),
          settings,
          CLOCK,
          new ConfigStreamHub());

  @Test
  void prepareEncryptsAndKeepsOnlyTheLastFourInTheClear() {
    JsonNode proposed = secrets.prepare(JUSO, SettingJson.of("  devkey-ABCD1234  "));

    assertThat(proposed.path("last4").asString()).isEqualTo("1234");
    assertThat(proposed.toString()).doesNotContain("devkey");
    byte[] envelope = Base64.getDecoder().decode(proposed.path("envelope").asString());
    assertThat(sealer.open(JUSO, envelope)).isEqualTo("devkey-ABCD1234");
    assertThatThrownBy(() -> sealer.open(TOSS, envelope)).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void emptyValueIsAClearRequest() {
    JsonNode proposed = secrets.prepare(JUSO, SettingJson.of("   "));

    assertThat(proposed.path("cleared").asBoolean()).isTrue();
    assertThat(proposed.has("envelope")).isFalse();
  }

  @Test
  void rejectsWhitespaceInsideTheToken() {
    assertThatThrownBy(() -> secrets.prepare(JUSO, SettingJson.of("two words")))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void rejectsNonStringValues() {
    assertThatThrownBy(() -> secrets.prepare(JUSO, SettingJson.of(42)))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void tossKeyMustMatchTheConfiguredMode() {
    when(settings.find("integrations.toss.mode")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> secrets.prepare(TOSS, SettingJson.of("live_sk_0000abcd")))
        .isInstanceOf(ProblemException.class);
    assertThat(secrets.prepare(TOSS, SettingJson.of("test_sk_0000abcd")).path("last4").asString())
        .isEqualTo("abcd");
  }

  @Test
  void applyStoresTheEnvelopeAndReadsBackDecrypted() {
    JsonNode proposed = secrets.prepare(JUSO, SettingJson.of("devkey-ABCD1234"));
    Actor actor = new Actor(7L, Set.of(Role.DEVELOPER));

    secrets.apply(actor, JUSO, proposed, UUID.randomUUID());

    ArgumentCaptor<byte[]> envelope = ArgumentCaptor.forClass(byte[].class);
    verify(rows).upsert(eq(JUSO), envelope.capture(), eq("1234"), eq(7L));
    when(rows.find(JUSO))
        .thenReturn(
            Optional.of(
                new IntegrationSecretRepository.Row(
                    JUSO, envelope.getValue(), "1234", CLOCK.instant(), null)));
    assertThat(secrets.secret(JUSO)).contains("devkey-ABCD1234");
  }

  @Test
  void clearRemovesTheEnvelope() {
    Actor actor = new Actor(7L, Set.of(Role.DEVELOPER));

    secrets.apply(actor, JUSO, secrets.prepare(JUSO, SettingJson.of("")), UUID.randomUUID());

    verify(rows).upsert(eq(JUSO), isNull(), isNull(), anyLong());
  }

  @Test
  void unsetSecretReadsAsEmpty() {
    when(rows.find(any())).thenReturn(Optional.empty());

    assertThat(secrets.secret(JUSO)).isEmpty();
  }

  @Test
  void epochChangeDropsTheCachedSecret() {
    ConfigStreamHub hub = new ConfigStreamHub();
    IntegrationSecrets cached =
        new IntegrationSecrets(
            sealer,
            rows,
            mock(ConfigEpoch.class),
            new SettingRegistry(new MockEnvironment()),
            settings,
            CLOCK,
            hub);
    when(rows.find(JUSO)).thenReturn(Optional.of(row(cipher.encrypt("old-ABCD1234"), "1234")));
    assertThat(cached.secret(JUSO)).contains("old-ABCD1234");

    when(rows.find(JUSO)).thenReturn(Optional.of(row(cipher.encrypt("new-WXYZ9876"), "9876")));
    hub.publish(new Epoch(2L, JUSO));

    assertThat(cached.secret(JUSO)).contains("new-WXYZ9876");
  }

  @Test
  void unreadableEnvelopeReadsAsEmptyInsteadOfThrowing() {
    when(rows.find(JUSO)).thenReturn(Optional.of(row(new byte[] {2, 1, 9}, "1234")));

    assertThat(secrets.secret(JUSO)).isEmpty();
  }

  @Test
  void resealMovesLegacyEnvelopesToTheCurrentFormat() {
    byte[] legacy = cipher.encrypt("old-ABCD1234");
    byte[] current = sealer.seal(JUSO, "cur-ABCD1234");
    when(rows.listSet()).thenReturn(java.util.List.of(row(legacy, "1234"), row(current, "1234")));
    when(rows.rewrap(eq(JUSO), any(), eq(legacy))).thenReturn(true);

    assertThat(secrets.resealStale()).isEqualTo(1);

    ArgumentCaptor<byte[]> next = ArgumentCaptor.forClass(byte[].class);
    verify(rows).rewrap(eq(JUSO), next.capture(), eq(legacy));
    assertThat(sealer.isCurrent(next.getValue())).isTrue();
    assertThat(sealer.open(JUSO, next.getValue())).isEqualTo("old-ABCD1234");
  }

  @Test
  void cloudflareTestSecretsAreRefused() {
    assertThatThrownBy(
            () ->
                secrets.prepare(
                    IntegrationSecrets.TURNSTILE_SECRET_KEY,
                    SettingJson.of("1x0000000000000000000000000000000AA")))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void shortSecretsShowNoLastFour() {
    assertThat(IntegrationSecrets.last4("abcde")).isEmpty();
    assertThat(IntegrationSecrets.last4("abcdefgh1234")).isEqualTo("1234");
  }

  private static IntegrationSecretRepository.Row row(byte[] envelope, String last4) {
    return new IntegrationSecretRepository.Row(JUSO, envelope, last4, CLOCK.instant(), null);
  }
}
