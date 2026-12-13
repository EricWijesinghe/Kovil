package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Permissions;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SellerStaffServiceTest {

  private static final long OWNER = 1L;
  private static final long INVITEE = 2L;
  private static final String PHONE = "+821012345678";

  private SellerStaffRepository repo;
  private SellerAccess access;
  private SellerStaffService service;

  @BeforeEach
  void setUp() {
    repo = mock(SellerStaffRepository.class);
    access = mock(SellerAccess.class);
    service = new SellerStaffService(repo, access);
    when(access.requireSeller(OWNER, Permissions.SELLER_STAFF_MANAGE)).thenReturn(OWNER);
    when(repo.activeUserIdByPhone(PHONE)).thenReturn(Optional.of(INVITEE));
  }

  @Test
  void inviteCreatesAPendingMembershipForAnActiveAccount() {
    UUID id = UUID.randomUUID();
    when(repo.insert(OWNER, INVITEE, SellerStaffRole.PRODUCTS, OWNER)).thenReturn(id);

    assertThat(service.invite(OWNER, PHONE, SellerStaffRole.PRODUCTS)).isEqualTo(id);
    verify(repo).insert(OWNER, INVITEE, SellerStaffRole.PRODUCTS, OWNER);
  }

  @Test
  void inviteRejectsMalformedPhone() {
    assertThatThrownBy(() -> service.invite(OWNER, "010-1234", SellerStaffRole.PRODUCTS))
        .isInstanceOf(ProblemException.class);
    verify(repo, never()).insert(anyLong(), anyLong(), any(), anyLong());
  }

  @Test
  void inviteFailsWhenNoActiveAccountHasThatPhone() {
    when(repo.activeUserIdByPhone(PHONE)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.invite(OWNER, PHONE, SellerStaffRole.PRODUCTS))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void inviteRefusesAnAccountThatOwnsASeller() {
    when(repo.isOwner(INVITEE)).thenReturn(true);

    assertThatThrownBy(() -> service.invite(OWNER, PHONE, SellerStaffRole.PRODUCTS))
        .isInstanceOf(ProblemException.class);
    verify(repo, never()).insert(anyLong(), anyLong(), any(), anyLong());
  }

  @Test
  void inviteRefusesAnAccountWithAnActiveOrPendingMembership() {
    when(repo.hasAnyMembership(INVITEE)).thenReturn(true);

    assertThatThrownBy(() -> service.invite(OWNER, PHONE, SellerStaffRole.ORDERS_CS))
        .isInstanceOf(ProblemException.class);
    verify(repo, never()).insert(anyLong(), anyLong(), any(), anyLong());
  }

  @Test
  void acceptingAPendingInvitationActivatesIt() {
    when(repo.acceptInvitation(INVITEE)).thenReturn(true);

    service.acceptInvitation(INVITEE);

    verify(repo).acceptInvitation(INVITEE);
  }

  @Test
  void acceptingWithoutAPendingInvitationIsNotFound() {
    when(repo.acceptInvitation(INVITEE)).thenReturn(false);

    assertThatThrownBy(() -> service.acceptInvitation(INVITEE))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void decliningRemovesThePendingInvitation() {
    when(repo.declineInvitation(INVITEE)).thenReturn(true);

    service.declineInvitation(INVITEE);

    verify(repo).declineInvitation(INVITEE);
  }

  @Test
  void invitationsListedForTheInviteeAreTheirPendingOnes() {
    PendingInvitation pending =
        new PendingInvitation(UUID.randomUUID(), "Kovil Shop", SellerStaffRole.PRODUCTS);
    when(repo.pendingInvitationsOf(INVITEE)).thenReturn(List.of(pending));

    assertThat(service.myInvitations(INVITEE)).containsExactly(pending);
  }

  @Test
  void nonManagerCannotInvite() {
    when(access.requireSeller(3L, Permissions.SELLER_STAFF_MANAGE))
        .thenThrow(ProblemException.forbidden("seller permission required"));

    assertThatThrownBy(() -> service.invite(3L, PHONE, SellerStaffRole.PRODUCTS))
        .isInstanceOf(ProblemException.class);
  }
}
