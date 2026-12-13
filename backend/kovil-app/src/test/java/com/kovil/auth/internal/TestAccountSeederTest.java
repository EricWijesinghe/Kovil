package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.security.Role;
import com.kovil.user.api.TestSellerAccountSeeded;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

class TestAccountSeederTest {

  private static final String SECRET = "JBSWY3DPEHPK3PXP";

  private final UserAccounts accounts = mock(UserAccounts.class);
  private final IdentityRepository identities = mock(IdentityRepository.class);
  private final PasswordEncoder encoder = mock(PasswordEncoder.class);
  private final FieldCipher cipher = mock(FieldCipher.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final TransactionTemplate tx = mock(TransactionTemplate.class);

  private static TestAccountsProperties props(boolean enabled, String password) {
    return new TestAccountsProperties(
        enabled,
        password,
        "c@test.kovil",
        "s@test.kovil",
        "a@test.kovil",
        "b@test.kovil",
        SECRET,
        null);
  }

  private TestAccountSeeder seeder(TestAccountsProperties props, String profile) {
    MockEnvironment env = new MockEnvironment();
    env.setActiveProfiles(profile);
    return new TestAccountSeeder(props, accounts, identities, encoder, cipher, events, tx, env);
  }

  private static UserAccount user(long id) {
    UserAccount u = mock(UserAccount.class);
    when(u.id()).thenReturn(id);
    return u;
  }

  @Test
  void refusesToStartUnderProd() {
    assertThatThrownBy(() -> seeder(props(true, "Passw0rd!"), "prod"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("prod");
  }

  @Test
  void refusesAShortPasswordWhenEnabled() {
    assertThatThrownBy(() -> seeder(props(true, "short"), "stg"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("password");
  }

  @Test
  void disabledSeederStartsAnywhereAndDoesNothing() {
    seeder(props(false, null), "prod").onReady();

    verify(tx, never()).executeWithoutResult(any());
  }

  @Test
  void createsMissingAccountsAdminsAndSellerEvent() {
    UserAccount customer = user(1L);
    UserAccount seller = user(2L);
    UserAccount adminA = user(3L);
    UserAccount adminB = user(4L);
    when(encoder.encode("Passw0rd!")).thenReturn("hash");
    when(accounts.findByEmail(anyString())).thenReturn(Optional.empty());
    when(accounts.createCustomer(eq("c@test.kovil"), any(), anyString(), anyString()))
        .thenReturn(customer);
    when(accounts.createCustomer(eq("s@test.kovil"), any(), anyString(), anyString()))
        .thenReturn(seller);
    when(accounts.createCustomer(eq("a@test.kovil"), any(), anyString(), anyString()))
        .thenReturn(adminA);
    when(accounts.createCustomer(eq("b@test.kovil"), any(), anyString(), anyString()))
        .thenReturn(adminB);
    when(identities.findPassword(anyLong())).thenReturn(Optional.empty());
    when(cipher.encrypt(anyString())).thenReturn(new byte[] {1});

    seeder(props(true, "Passw0rd!"), "stg").seed();

    verify(identities).insertPassword(1L, "hash");
    verify(identities).insertPassword(2L, "hash");
    verify(accounts).grantRoleIfAbsent(3L, Role.ADMIN);
    verify(accounts).grantRoleIfAbsent(4L, Role.ADMIN);
    verify(accounts, never()).grantRoleIfAbsent(2L, Role.ADMIN);
    verify(identities).insertTotp(eq(3L), any(), eq(0L));
    verify(identities, never()).insertTotp(eq(4L), any(), anyLong());
    verify(events).publishEvent(new TestSellerAccountSeeded(2L, 3L));
  }

  @Test
  void decodesAuthenticatorBase32Secrets() {
    assertThat(TestAccountSeeder.Base32.decode("JBSWY3DPEHPK3PXP"))
        .isEqualTo(
            "Hello!\u00de\u00ad\u00be\u00ef"
                .getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
    assertThatThrownBy(() -> TestAccountSeeder.Base32.decode("not base32!"))
        .isInstanceOf(IllegalStateException.class);
  }
}
