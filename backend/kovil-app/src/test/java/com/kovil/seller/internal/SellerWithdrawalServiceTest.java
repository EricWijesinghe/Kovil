package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.seller.api.SellerClaimQuery;
import com.kovil.seller.api.SellerOrderQuery;
import com.kovil.seller.api.SellerWithdrawalCompleted;
import com.kovil.seller.api.SellerWithdrawalRequested;
import com.kovil.seller.api.SettlementHoldQuery;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;

class SellerWithdrawalServiceTest {

  private static final long SELLER = 42L;
  private static final Actor ACTOR = new Actor(SELLER, Set.of(Role.SELLER));

  private SellerWithdrawalRepository repo;
  private SellerOrderQuery orders;
  private SellerClaimQuery claims;
  private SettlementHoldQuery holds;
  private AuditWriter audit;
  private ApplicationEventPublisher events;
  private SellerWithdrawalService service;

  @BeforeEach
  void setUp() {
    repo = mock(SellerWithdrawalRepository.class);
    orders = mock(SellerOrderQuery.class);
    claims = mock(SellerClaimQuery.class);
    holds = mock(SettlementHoldQuery.class);
    audit = mock(AuditWriter.class);
    events = mock(ApplicationEventPublisher.class);
    service = new SellerWithdrawalService(repo, orders, claims, holds, audit, events);
  }

  @Test
  void requestIsRefusedWhileAnOrderIsOpen() {
    openCounts(1, 0, 0);

    assertBlocked(ErrorCode.WITHDRAWAL_BLOCKED);
    verify(repo, never()).insertRequested(any(), anyLong());
  }

  @Test
  void requestIsRefusedWhileAClaimIsOpen() {
    openCounts(0, 1, 0);

    assertBlocked(ErrorCode.WITHDRAWAL_BLOCKED);
    verify(repo, never()).insertRequested(any(), anyLong());
  }

  @Test
  void requestIsRefusedWhileASettlementHoldIsOpen() {
    openCounts(0, 0, 1);

    assertBlocked(ErrorCode.WITHDRAWAL_BLOCKED);
    verify(repo, never()).insertRequested(any(), anyLong());
  }

  @Test
  void requestIsRefusedWhenEveryKindIsOpen() {
    openCounts(2, 1, 3);

    assertBlocked(ErrorCode.WITHDRAWAL_BLOCKED);
  }

  @Test
  void requestInsertsAndAuditsWhenNothingIsOpen() {
    openCounts(0, 0, 0);
    Instant since = Instant.parse("2026-12-08T00:00:00Z");
    when(repo.insertRequested(any(), eq(SELLER))).thenReturn(since);

    var view = service.request(ACTOR);

    assertThat(view.status()).isEqualTo("REQUESTED");
    assertThat(view.requestedAt()).isEqualTo(since);
    assertThat(view.canRequest()).isFalse();
    verify(audit).append(any(AuditEvent.class));
    verify(events).publishEvent(new SellerWithdrawalRequested(SELLER));
  }

  @Test
  void secondOpenRequestIsRefused() {
    when(repo.findFiled(SELLER)).thenReturn(Optional.of(filed("REQUESTED")));

    assertThatThrownBy(() -> service.request(ACTOR))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.WITHDRAWAL_ALREADY_REQUESTED);
    verify(repo, never()).insertRequested(any(), anyLong());
  }

  @Test
  void racingInsertMapsToAlreadyRequested() {
    openCounts(0, 0, 0);
    when(repo.insertRequested(any(), eq(SELLER)))
        .thenThrow(new DuplicateKeyException("seller_withdrawal_open"));

    assertThatThrownBy(() -> service.request(ACTOR))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.WITHDRAWAL_ALREADY_REQUESTED);
  }

  @Test
  void requestIsRefusedAfterTheRequestWasCompleted() {
    when(repo.findFiled(SELLER)).thenReturn(Optional.of(filed("COMPLETED")));

    assertThatThrownBy(() -> service.request(ACTOR))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.WITHDRAWAL_ALREADY_REQUESTED);
    verify(repo, never()).insertRequested(any(), anyLong());
  }

  @Test
  void hasFiledWithdrawalReflectsAnyRequest() {
    assertThat(service.hasFiledWithdrawal(SELLER)).isFalse();
    when(repo.findFiled(SELLER)).thenReturn(Optional.of(filed("COMPLETED")));

    assertThat(service.hasFiledWithdrawal(SELLER)).isTrue();
  }

  @Test
  void statusReportsRequestedWhileOpen() {
    openCounts(0, 0, 0);
    when(repo.findFiled(SELLER)).thenReturn(Optional.of(filed("REQUESTED")));

    assertThat(service.status(SELLER).status()).isEqualTo("REQUESTED");
  }

  @Test
  void completeClosesAnOpenRequestWhenNothingIsLeft() {
    UUID id = UUID.randomUUID();
    openCounts(0, 0, 0);
    when(repo.findSellerOf(id)).thenReturn(Optional.of(SELLER));
    when(repo.markCompleted(id)).thenReturn(true);
    when(repo.findFiled(SELLER)).thenReturn(Optional.of(filed("COMPLETED")));

    var view = service.complete(id, new Actor(1L, Set.of(Role.ADMIN)));

    assertThat(view.status()).isEqualTo("COMPLETED");
    verify(events).publishEvent(new SellerWithdrawalCompleted(SELLER));
    verify(audit).append(argThat(e -> e.action().equals("SELLER_WITHDRAWAL_COMPLETED")));
  }

  @Test
  void completeIsRefusedWhileItemsAreOpen() {
    UUID id = UUID.randomUUID();
    openCounts(1, 0, 0);
    when(repo.findSellerOf(id)).thenReturn(Optional.of(SELLER));

    assertThatThrownBy(() -> service.complete(id, new Actor(1L, Set.of(Role.ADMIN))))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.WITHDRAWAL_BLOCKED);
    verify(repo, never()).markCompleted(any());
    verify(events, never()).publishEvent(any(SellerWithdrawalCompleted.class));
  }

  @Test
  void completeOfANonOpenRequestIsRefused() {
    UUID id = UUID.randomUUID();
    when(repo.findSellerOf(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.complete(id, new Actor(1L, Set.of(Role.ADMIN))))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.WITHDRAWAL_NOT_REQUESTED);
  }

  @Test
  void completeLosingARaceIsRefused() {
    UUID id = UUID.randomUUID();
    openCounts(0, 0, 0);
    when(repo.findSellerOf(id)).thenReturn(Optional.of(SELLER));
    when(repo.markCompleted(id)).thenReturn(false);

    assertThatThrownBy(() -> service.complete(id, new Actor(1L, Set.of(Role.ADMIN))))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.WITHDRAWAL_NOT_REQUESTED);
    verify(events, never()).publishEvent(any(SellerWithdrawalCompleted.class));
  }

  private static SellerWithdrawalRepository.Filed filed(String status) {
    return new SellerWithdrawalRepository.Filed(UUID.randomUUID(), status, Instant.EPOCH);
  }

  private void openCounts(long o, long c, long h) {
    when(orders.openCount(SELLER)).thenReturn(o);
    when(claims.openCount(SELLER)).thenReturn(c);
    when(holds.openHoldCount(SELLER)).thenReturn(h);
  }

  private void assertBlocked(String code) {
    assertThatThrownBy(() -> service.request(ACTOR))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT);
              assertThat(e.code()).isEqualTo(code);
            });
  }
}
