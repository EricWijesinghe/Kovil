package com.kovil.user.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.internal.UserRepository;
import com.kovil.user.internal.UserRow;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class UserAccountsTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);
  private final UserRepository repository = mock(UserRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final UserAccounts accounts =
      new UserAccounts(
          repository,
          new FieldCipher(() -> new SecretKeySpec(new byte[32], "AES")),
          new BlindIndex(new CryptoProperties(KEY, KEY)),
          events);

  @Test
  void localeFromAcceptLanguageHeader() {
    assertThat(UserAccounts.localeFrom(null)).isEqualTo("en");
    assertThat(UserAccounts.localeFrom("ko-KR,ko;q=0.9,en;q=0.8")).isEqualTo("ko-KR");
    assertThat(UserAccounts.localeFrom("EN-us")).isEqualTo("en-US");
    assertThat(UserAccounts.localeFrom("ja")).isEqualTo("ja");
    assertThat(UserAccounts.localeFrom("xx_YY")).isEqualTo("en");
  }

  @Test
  void emailIsNormalisedBeforeLookup() {
    assertThat(UserAccounts.normalizeEmail("  Buyer@Example.COM ")).isEqualTo("buyer@example.com");
  }

  @Test
  void adminCannotChangeOwnStatus() {
    UUID self = UUID.randomUUID();

    assertThatThrownBy(() -> accounts.changeStatus(self, true, self, UserStatus.LOCKED))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).code()).isEqualTo(ErrorCode.AUTH_FORBIDDEN));
    verify(repository, never()).updateStatus(anyLong(), anyString());
  }

  @Test
  void adminCannotLockAnotherAdmin() {
    UUID target = stubAccount(List.of("ADMIN"));

    assertThatThrownBy(
            () -> accounts.changeStatus(UUID.randomUUID(), false, target, UserStatus.LOCKED))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).code()).isEqualTo(ErrorCode.AUTH_FORBIDDEN));
    verify(repository, never()).updateStatus(anyLong(), anyString());
  }

  @Test
  void adminCannotUnsuspendTheKovilOperatorAccount() {
    UUID operator = SystemAccounts.KOVIL_OPERATOR_PUBLIC_ID;

    assertThatThrownBy(
            () -> accounts.changeStatus(UUID.randomUUID(), true, operator, UserStatus.ACTIVE))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).code()).isEqualTo(ErrorCode.AUTH_FORBIDDEN));
    verify(repository, never()).updateStatus(anyLong(), anyString());
  }

  @Test
  void lockingCustomerUpdatesRowAndPublishesEvent() {
    UUID target = stubAccount(List.of("CUSTOMER"));

    accounts.changeStatus(UUID.randomUUID(), false, target, UserStatus.LOCKED);

    verify(repository).updateStatus(7L, "LOCKED");
    verify(events).publishEvent(new UserStatusChanged(7L, target, UserStatus.LOCKED));
  }

  @Test
  void unknownTargetIsNotFound() {
    UUID missing = UUID.randomUUID();
    when(repository.findByPublicId(missing)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> accounts.require(missing))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).code()).isEqualTo(ErrorCode.NOT_FOUND));
  }

  private UUID stubAccount(List<String> roles) {
    UUID publicId = UUID.randomUUID();
    when(repository.findByPublicId(publicId))
        .thenReturn(Optional.of(new UserRow(7L, publicId, "Name", "en", "ACTIVE")));
    when(repository.roles(anyLong())).thenReturn(roles.stream().map(Role::valueOf).toList());
    return publicId;
  }
}
