package com.kovil.rbac.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.rbac.PendingInvitation;
import com.kovil.rbac.SellerAccess;
import com.kovil.rbac.SellerStaffRole;
import com.kovil.rbac.SellerStaffService;
import com.kovil.shared.error.ProblemException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

class SellerStaffControllerTest {

  private final SellerStaffService staff = mock(SellerStaffService.class);
  private final SellerStaffController controller =
      new SellerStaffController(staff, mock(SellerAccess.class));

  private static Authentication user(long id) {
    return new UsernamePasswordAuthenticationToken(String.valueOf(id), null, List.of());
  }

  @Test
  void acceptAndDeclineActOnTheCallersOwnInvitation() {
    controller.acceptInvitation(user(21L));
    controller.declineInvitation(user(22L));

    verify(staff).acceptInvitation(21L);
    verify(staff).declineInvitation(22L);
  }

  @Test
  void myInvitationsShowTheShopAndRole() {
    UUID id = UUID.randomUUID();
    when(staff.myInvitations(21L))
        .thenReturn(List.of(new PendingInvitation(id, "Kovil Shop", SellerStaffRole.ORDERS_CS)));

    var views = controller.myInvitations(user(21L));

    assertThat(views).hasSize(1);
    assertThat(views.get(0).id()).isEqualTo(id);
    assertThat(views.get(0).shopName()).isEqualTo("Kovil Shop");
    assertThat(views.get(0).role()).isEqualTo("ORDERS_CS");
  }

  @Test
  void unknownRoleOnInviteIsABadRequestNotAServerError() {
    assertThatThrownBy(
            () ->
                controller.invite(
                    user(1L), new SellerStaffController.InviteRequest("+821012345678", "OWNER")))
        .isInstanceOf(ProblemException.class);
    verify(staff, org.mockito.Mockito.never())
        .invite(
            org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any());
  }
}
