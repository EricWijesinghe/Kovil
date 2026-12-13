package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.security.Role;
import com.kovil.user.api.TestSellerAccountSeeded;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

class TestAccountSeederTest {

  /** 32 base32 characters = 20 bytes, the RFC 4226 recommended key size. */
  private static final String SECRET = "JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP";

  private static final String PASSWORD = "stg-only-Passw0rd";

  private final UserAccounts accounts = mock(UserAccounts.class);
  private final IdentityRepository identities = mock(IdentityRepository.class);
  private final PasswordEncoder encoder = mock(PasswordEncoder.class);
  private final FieldCipher cipher = mock(FieldCipher.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final TransactionTemplate tx = mock(TransactionTemplate.class);
  private final JdbcClient jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);

  private static TestAccountsProperties props(boolean enabled, String password, String totpA) {
    return new TestAccountsProperties(
        enabled,
        password,
        "c@test.kovil",
        "s@test.kovil",
        "a@test.kovil",
        "b@test.kovil",
        totpA,
        SECRET);
  }

  private TestAccountSeeder seeder(TestAccountsProperties props, String... profiles) {
    MockEnvironment env = new MockEnvironment();
    env.setActiveProfiles(profiles);
    return new TestAccountSeeder(
        props, accounts, identities, encoder, cipher, events, tx, jdbc, env);
  }

  private static UserAccount user(long id, String name) {
    return new UserAccount(id, UUID.randomUUID(), name, "ko", UserStatus.ACTIVE, Set.of());
  }

  @Test
  void refusesProdAndUatAndUnnamedProfiles() {
    TestAccountsProperties on = props(true, PASSWORD, SECRET);
    assertThatThrownBy(() -> seeder(on, "prod")).hasMessageContaining("prod");
    assertThatThrownBy(() -> seeder(on, "stg", "prod")).hasMessageContaining("prod");
    assertThatThrownBy(() -> seeder(on, "uat")).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> seeder(on)).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void refusesAShortPasswordOrMissingAdminSecret() {
    assertThatThrownBy(() -> seeder(props(true, "Passw0rd!", SECRET), "stg"))
        .hasMessageContaining("password");
    assertThatThrownBy(() -> seeder(props(true, PASSWORD, " "), "stg"))
        .hasMessageContaining("TOTP");
  }

  @Test
  void redactsSecretsInToString() {
    assertThat(props(true, PASSWORD, SECRET).toString())
        .doesNotContain(PASSWORD)
        .doesNotContain(SECRET);
  }

  @Test
  void disabledSeederStartsAnywhereAndDoesNothing() {
    seeder(props(false, null, null), "prod").onReady();

    verify(tx, never()).executeWithoutResult(any());
  }

  @Test
  void workerTasksDoNotSeed() {
    seeder(props(true, PASSWORD, SECRET), "stg", "worker").onReady();

    verify(tx, never()).executeWithoutResult(any());
  }

  @Test
  void createsMissingAccountsAdminsTotpAndSellerEvent() {
    when(encoder.encode(PASSWORD)).thenReturn("hash");
    when(accounts.findByEmail(anyString())).thenReturn(Optional.empty());
    when(accounts.createCustomer(eq("c@test.kovil"), any(), anyString(), anyString()))
        .thenReturn(user(1L, "Test Customer"));
    when(accounts.createCustomer(eq("s@test.kovil"), any(), anyString(), anyString()))
        .thenReturn(user(2L, "테스트 판매자"));
    when(accounts.createCustomer(eq("a@test.kovil"), any(), anyString(), anyString()))
        .thenReturn(user(3L, "테스트 관리자 A"));
    when(accounts.createCustomer(eq("b@test.kovil"), any(), anyString(), anyString()))
        .thenReturn(user(4L, "테스트 관리자 B"));
    when(cipher.encrypt(anyString())).thenReturn(new byte[] {1});

    seeder(props(true, PASSWORD, SECRET), "stg").seed();

    verify(identities).insertPassword(1L, "hash");
    verify(identities).insertPassword(2L, "hash");
    verify(accounts).grantRoleIfAbsent(3L, Role.ADMIN);
    verify(accounts).grantRoleIfAbsent(4L, Role.ADMIN);
    verify(accounts, never()).grantRoleIfAbsent(2L, Role.ADMIN);
    verify(identities).insertTotp(eq(3L), any(), eq(0L));
    verify(identities).insertTotp(eq(4L), any(), eq(0L));
    verify(events).publishEvent(new TestSellerAccountSeeded(2L, 3L));
  }

  @Test
  void neverTakesOverARealAccountWithAConfiguredEmail() {
    when(encoder.encode(PASSWORD)).thenReturn("hash");
    when(accounts.findByEmail("c@test.kovil")).thenReturn(Optional.of(user(9L, "Real Person")));

    assertThatThrownBy(() -> seeder(props(true, PASSWORD, SECRET), "stg").seed())
        .isInstanceOf(IllegalStateException.class)
        .hasMessageNotContaining("c@test.kovil");
    verify(identities, never()).insertPassword(anyLong(), anyString());
    verify(accounts, never()).grantRoleIfAbsent(anyLong(), any());
  }

  @Test
  void refusesATotpSecretShorterThan128Bits() {
    when(encoder.encode(PASSWORD)).thenReturn("hash");
    when(accounts.findByEmail(anyString())).thenReturn(Optional.empty());
    when(accounts.createCustomer(anyString(), any(), anyString(), anyString()))
        .thenReturn(user(5L, "x"));

    assertThatThrownBy(() -> seeder(props(true, PASSWORD, "JBSWY3DPEHPK3PXP"), "stg").seed())
        .hasMessageContaining("128");
  }

  @Test
  void decodesAuthenticatorBase32SecretsIgnoringWhitespace() {
    assertThat(TestAccountSeeder.Base32.decode("JBSWY3DP EHPK3PXP\n"))
        .isEqualTo("Hello!\u00de\u00ad\u00be\u00ef".getBytes(StandardCharsets.ISO_8859_1));
    assertThatThrownBy(() -> TestAccountSeeder.Base32.decode("not base32!"))
        .isInstanceOf(IllegalStateException.class);
  }
}
