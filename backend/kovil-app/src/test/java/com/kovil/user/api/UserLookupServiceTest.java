package com.kovil.user.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.user.api.UserLookupDtos.AdminUserDto;
import com.kovil.user.api.UserLookupDtos.SupportUserView;
import com.kovil.user.api.UserLookupDtos.UserSearchHit;
import com.kovil.user.internal.UserLookupRepository;
import com.kovil.user.internal.UserRepository;
import com.kovil.user.internal.UserRepository.EncryptedContacts;
import com.kovil.user.internal.UserRow;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class UserLookupServiceTest {

  private static final Actor STAFF = new Actor(42L, Set.of(Role.STAFF));
  private static final UUID USER = UUID.fromString("0196a000-0000-7000-8000-00000000dd01");

  private UserRepository users;
  private UserLookupRepository lookup;
  private UserAccounts accounts;
  private FieldCipher cipher;
  private AuditWriter audit;
  private RateLimiter limiter;
  private UserLookupService service;

  @BeforeEach
  void setUp() {
    users = mock(UserRepository.class);
    lookup = mock(UserLookupRepository.class);
    accounts = mock(UserAccounts.class);
    cipher = mock(FieldCipher.class);
    audit = mock(AuditWriter.class);
    limiter = mock(RateLimiter.class);
    service = new UserLookupService(users, lookup, accounts, cipher, audit, limiter);
  }

  @Test
  void searchNeedsTwoCharactersAndSpendsNoRateToken() {
    assertThatThrownBy(() -> service.search(STAFF, "a", null, 20)).isInstanceOf(ApiException.class);
    verifyNoInteractions(limiter);
  }

  @Test
  void searchIsRateLimitedPerCaller() {
    when(lookup.searchNames(anyString(), any(Long.class), any(Integer.class)))
        .thenReturn(List.of());

    service.search(STAFF, "mia", null, 20);

    verify(limiter).consume("42", UserLookupService.SEARCH_RULE);
  }

  @Test
  void nameSearchReturnsMaskedHitsOnly() {
    when(lookup.searchNames(anyString(), any(Long.class), any(Integer.class)))
        .thenReturn(
            List.of(
                new UserLookupRepository.NameRow(
                    7L, USER, "Mia Tran", new byte[] {1}, new byte[] {2})));
    when(lookup.memberStats(7L))
        .thenReturn(
            new UserLookupRepository.MemberStats(Instant.parse("2026-12-08T00:00:00Z"), 4, "KR"));
    when(cipher.decrypt(any()))
        .thenAnswer(
            inv -> ((byte[]) inv.getArgument(0))[0] == 1 ? "+821012345678" : "mia@gmail.com");

    var page = service.search(STAFF, "mia", null, 20);

    assertThat(page.items()).hasSize(1);
    UserSearchHit hit = page.items().get(0);
    assertThat(hit.displayName()).isEqualTo("M** T***");
    assertThat(hit.phoneMasked()).isEqualTo("+********5678");
    assertThat(hit.emailMasked()).isEqualTo("m***@g***.com");
    assertThat(hit.orderCount()).isEqualTo(4);
    assertThat(hit.nationalityCode()).isEqualTo("KR");
  }

  @Test
  void nameSearchLeavesNationalityNullWhenUnset() {
    when(lookup.searchNames(anyString(), any(Long.class), any(Integer.class)))
        .thenReturn(
            List.of(
                new UserLookupRepository.NameRow(
                    7L, USER, "Mia Tran", new byte[] {1}, new byte[] {2})));
    when(lookup.memberStats(7L))
        .thenReturn(
            new UserLookupRepository.MemberStats(Instant.parse("2026-12-08T00:00:00Z"), 0, null));

    var page = service.search(STAFF, "mia", null, 20);

    assertThat(page.items().get(0).nationalityCode()).isNull();
  }

  @Test
  void staffAccountsMaskEmailAndCarryTwoFactorAndLastAction() {
    Instant at = Instant.parse("2026-12-08T02:20:00Z");
    when(lookup.staffAccounts(anyLong(), anyInt(), any()))
        .thenReturn(
            List.of(
                new UserLookupRepository.StaffRow(
                    7L,
                    USER,
                    "Mia Tran",
                    "ACTIVE",
                    new byte[] {1},
                    new byte[] {2},
                    List.of("ADMIN"),
                    true,
                    "PRODUCT_DELETE",
                    at,
                    "REVIEW")));
    when(cipher.decrypt(any()))
        .thenAnswer(
            inv -> ((byte[]) inv.getArgument(0))[0] == 1 ? "+821012345678" : "ops@kovil.style");

    var page = service.staffAccounts(null, null, 20);
    assertThat(page.items().get(0).staffPreset()).isEqualTo("REVIEW");

    AdminUserDto row = page.items().get(0);
    assertThat(row.emailMasked()).isEqualTo("o***@k***.style");
    assertThat(row.phoneMasked()).isEqualTo("+********5678");
    assertThat(row.twoFactorEnabled()).isTrue();
    assertThat(row.lastAction()).isEqualTo("PRODUCT_DELETE");
    assertThat(row.lastActionAt()).isEqualTo(at);
  }

  @Test
  void likeWildcardsMatchLiterally() {
    assertThat(UserLookupService.likePattern("50%_off")).isEqualTo("%50\\%\\_off%");
  }

  @Test
  void supportViewIsMaskedAndAuditedInTheSameCall() {
    UserRow row = new UserRow(7L, USER, "Mia Tran", "en", "ACTIVE");
    when(users.findByPublicId(USER)).thenReturn(Optional.of(row));
    when(users.findEncryptedContactsById(7L))
        .thenReturn(Optional.of(new EncryptedContacts(7L, new byte[] {2}, new byte[] {1})));
    when(users.roles(7L)).thenReturn(List.of(Role.CUSTOMER));
    when(cipher.decrypt(new byte[] {1})).thenReturn("+821012345678");
    when(cipher.decrypt(new byte[] {2})).thenReturn("mia@example.com");

    SupportUserView view = service.supportView(STAFF, USER);

    assertThat(view.phoneMasked()).isEqualTo("+********5678");
    assertThat(view.emailMasked()).isEqualTo("m***@e***.com");
    assertThat(view.displayName()).isEqualTo("M** T***");
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo(UserLookupService.SUPPORT_VIEW_ACTION);
    assertThat(event.getValue().targetId()).isEqualTo(USER.toString());
    assertThat(event.getValue().actorId()).isEqualTo(42L);
    assertThat(event.getValue().after()).isNull();
  }

  @Test
  void malformedCursorIsRefusedNotServerError() {
    assertThatThrownBy(() -> service.search(STAFF, "mia", "%%%", 20))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void unknownUserIsNotFoundAndNothingIsAudited() {
    when(users.findByPublicId(USER)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.supportView(STAFF, USER)).isInstanceOf(ApiException.class);
    verify(audit, never()).append(any());
  }
}
