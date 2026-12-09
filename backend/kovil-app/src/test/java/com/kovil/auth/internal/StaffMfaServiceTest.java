package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StaffMfaServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-09T00:00:00Z");
  private final UUID publicId = UUID.randomUUID();
  private final UserAccount admin =
      new UserAccount(7L, publicId, "Kim", "ko-KR", UserStatus.ACTIVE, Set.of(Role.ADMIN));
  private final UserAccounts accounts = mock(UserAccounts.class);
  private final IdentityRepository identities = mock(IdentityRepository.class);
  private final FieldCipher cipher = mock(FieldCipher.class);
  private final StaffMfaService mfa =
      new StaffMfaService(accounts, identities, cipher, Clock.fixed(NOW, ZoneOffset.UTC));

  StaffMfaServiceTest() {
    when(accounts.require(publicId)).thenReturn(admin);
    when(cipher.encrypt(any()))
        .thenAnswer(inv -> ((String) inv.getArgument(0)).getBytes(StandardCharsets.UTF_8));
    when(cipher.decrypt(any()))
        .thenAnswer(inv -> new String((byte[]) inv.getArgument(0), StandardCharsets.UTF_8));
  }

  @Test
  void startStoresPendingSecretAndReturnsMatchingUri() {
    AuthDtos.TotpSetup setup = mfa.start(publicId);

    verify(identities).upsertPendingTotp(eq(7L), any());
    verify(identities, never()).insertTotp(anyLong(), any(), anyLong());
    assertThat(setup.secret()).matches("[A-Z2-7]{32}");
    assertThat(setup.otpauthUri())
        .startsWith("otpauth://totp/KOVIL%3AKim?")
        .contains("secret=" + setup.secret())
        .contains("digits=6");
  }

  @Test
  void wrongCodeActivatesNothing() {
    when(identities.hasTotp(7L)).thenReturn(false);
    when(identities.findPendingTotp(7L)).thenReturn(Optional.of(pendingSecret()));

    assertThatThrownBy(() -> mfa.confirm(publicId, "000000")).isInstanceOf(ApiException.class);

    verify(identities, never()).insertTotp(anyLong(), any(), anyLong());
    verify(identities, never()).replaceRecoveryCodes(anyLong(), any());
  }

  @Test
  void validCodeActivatesTotpAndReturnsTenHashedRecoveryCodes() {
    when(identities.hasTotp(7L)).thenReturn(false);
    when(identities.findPendingTotp(7L)).thenReturn(Optional.of(pendingSecret()));
    String code = TotpVerifier.code(KEY, NOW.getEpochSecond() / TotpVerifier.STEP_SECONDS);

    AuthDtos.RecoveryCodes out = mfa.confirm(publicId, code);

    assertThat(out.codes()).hasSize(StaffRecoveryCodes.COUNT);
    verify(identities)
        .insertTotp(eq(7L), any(), eq(NOW.getEpochSecond() / TotpVerifier.STEP_SECONDS));
    verify(identities)
        .replaceRecoveryCodes(
            eq(7L), eq(out.codes().stream().map(StaffRecoveryCodes::hash).toList()));
  }

  @Test
  void recoveryCodeHashIgnoresCaseDashesAndSpaces() {
    assertThat(StaffRecoveryCodes.hash("abcde-fgh23"))
        .isEqualTo(StaffRecoveryCodes.hash("ABCDEFGH23"));
    assertThat(StaffRecoveryCodes.hash("ABCDE FGH23"))
        .isEqualTo(StaffRecoveryCodes.hash("ABCDEFGH23"));
  }

  @Test
  void generatedRecoveryCodesUseDisplayFormat() {
    List<String> codes = StaffRecoveryCodes.generate(new SecureRandom());

    assertThat(codes).allMatch(c -> c.matches("[A-HJ-KMNP-TV-Z2-9]{5}-[A-HJ-KMNP-TV-Z2-9]{5}"));
  }

  @Test
  void base32MatchesRfc4648Vector() {
    assertThat(StaffMfaService.base32("foobar".getBytes(StandardCharsets.US_ASCII)))
        .isEqualTo("MZXW6YTBOI");
  }

  private static final byte[] KEY = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);

  private static byte[] pendingSecret() {
    return Base64.getEncoder().encodeToString(KEY).getBytes(StandardCharsets.UTF_8);
  }
}
