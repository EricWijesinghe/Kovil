package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.notify.api.NotifyApi;
import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import com.kovil.returns.api.ReturnDtos.ReturnView;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.api.ReturnStatus;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AdminReturnServiceTest {

  @Test
  void listClampsLimitToMaximum() {
    ReturnRepository repo = mock(ReturnRepository.class);
    when(repo.listForAdmin(any(), any(), anyBoolean(), eq(100))).thenReturn(List.of());

    service(repo).list(null, null, null, 5000);

    verify(repo).listForAdmin(null, null, false, 100);
  }

  @Test
  void listUsesDefaultLimitWhenAbsent() {
    ReturnRepository repo = mock(ReturnRepository.class);
    when(repo.listForAdmin(any(), any(), anyBoolean(), eq(50))).thenReturn(List.of());

    assertThat(service(repo).list(null, null, null, null)).isEmpty();
  }

  @Test
  void helpFilterIsPassedToRepository() {
    ReturnRepository repo = mock(ReturnRepository.class);
    when(repo.listForAdmin(any(), any(), eq(true), eq(50))).thenReturn(List.of());

    service(repo).list(null, null, true, null);

    verify(repo).listForAdmin(null, null, true, 50);
  }

  @Test
  void getUnknownIdIsNotFound() {
    ReturnRepository repo = mock(ReturnRepository.class);
    when(repo.findById(any())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service(repo).get(UUID.randomUUID())).isInstanceOf(ApiException.class);
  }

  private static AdminReturnService service(ReturnRepository repo) {
    return new AdminReturnService(
        repo, mock(UserAccounts.class), mock(NotifyApi.class), mock(AuditWriter.class));
  }

  @Test
  void maskKeepsFirstCharacterOnly() {
    assertThat(AdminReturnService.maskName("홍길동")).isEqualTo("홍**");
    assertThat(AdminReturnService.maskName("A")).isEqualTo("*");
    assertThat(AdminReturnService.maskName("  ")).isNull();
    assertThat(AdminReturnService.maskName(null)).isNull();
  }

  @Test
  void detailViewCarriesMaskedBuyerAndPhotoCount() {
    UUID id = UUID.randomUUID();
    ReturnRow row = row(id, 7L, 9L);
    ReturnRepository repo = mock(ReturnRepository.class);
    UserAccounts users = mock(UserAccounts.class);
    when(repo.findById(id)).thenReturn(Optional.of(row));
    when(repo.photoCount(id)).thenReturn(2);
    when(users.findById(7L))
        .thenReturn(
            Optional.of(new UserAccount(7L, UUID.randomUUID(), "홍길동", "ko", null, Set.of())));

    ReturnView view =
        new AdminReturnService(repo, users, mock(NotifyApi.class), mock(AuditWriter.class)).get(id);

    assertThat(view.buyerNameMasked()).isEqualTo("홍**");
    assertThat(view.photoCount()).isEqualTo(2);
  }

  @Test
  void sellerOpinionNotifiesSellerAndAudits() {
    UUID id = UUID.randomUUID();
    ReturnRepository repo = mock(ReturnRepository.class);
    NotifyApi notify = mock(NotifyApi.class);
    AuditWriter audit = mock(AuditWriter.class);
    when(repo.findById(id)).thenReturn(Optional.of(row(id, 7L, 9L)));

    new AdminReturnService(repo, mock(UserAccounts.class), notify, audit)
        .requestSellerOpinion(new Actor(3L, Set.of(Role.ADMIN)), id);

    verify(notify)
        .enqueue(
            eq(9L), eq(NotifyCategory.SERVICE), eq(TemplateKey.RETURN_OPINION_REQUESTED), anyMap());
    ArgumentCaptor<AuditEvent> event = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(event.capture());
    assertThat(event.getValue().action()).isEqualTo(AdminReturnService.OPINION_ACTION);
    assertThat(event.getValue().actorId()).isEqualTo(3L);
  }

  @Test
  void sellerOpinionOnMissingClaimNotifiesNobody() {
    UUID id = UUID.randomUUID();
    ReturnRepository repo = mock(ReturnRepository.class);
    NotifyApi notify = mock(NotifyApi.class);
    when(repo.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(
            () ->
                new AdminReturnService(
                        repo, mock(UserAccounts.class), notify, mock(AuditWriter.class))
                    .requestSellerOpinion(new Actor(3L, Set.of(Role.ADMIN)), id))
        .isInstanceOf(ApiException.class);
    verify(notify, never()).enqueue(anyLong(), any(), any(), any());
  }

  private static ReturnRow row(UUID id, long buyerId, long sellerId) {
    return new ReturnRow(
        id,
        UUID.randomUUID(),
        UUID.randomUUID(),
        UUID.randomUUID(),
        buyerId,
        sellerId,
        ReturnKind.RETURN,
        ReturnReason.NOT_AS_DESCRIBED,
        1,
        null,
        ReturnStatus.REJECTED,
        null,
        null,
        null,
        null,
        Instant.parse("2026-12-09T01:00:00Z"),
        null,
        "착용 흔적",
        Instant.parse("2026-12-09T02:00:00Z"),
        null,
        null,
        null,
        null,
        null,
        null);
  }
}
