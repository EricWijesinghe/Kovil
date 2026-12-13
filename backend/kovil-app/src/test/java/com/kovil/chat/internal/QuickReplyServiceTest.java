package com.kovil.chat.internal;

import static com.kovil.shared.security.Permissions.SELLER_CS_WRITE;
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

import com.kovil.chat.api.QuickReplyDtos.CreateQuickReplyRequest;
import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QuickReplyServiceTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC);

  private static final long SELLER = 7L;
  private static final long CS_STAFF = 70L;
  private static final long CUSTOMER = 99L;

  private final QuickReplyRepository repo = mock(QuickReplyRepository.class);
  private final SellerAccessGuard access = mock(SellerAccessGuard.class);
  private final QuickReplyService service = new QuickReplyService(repo, access, CLOCK);

  QuickReplyServiceTest() {
    when(access.requireSeller(SELLER, SELLER_CS_WRITE)).thenReturn(SELLER);
    when(access.requireSeller(CS_STAFF, SELLER_CS_WRITE)).thenReturn(SELLER);
    when(access.requireSeller(eq(CUSTOMER), anyString()))
        .thenThrow(ProblemException.forbidden("not a seller account"));
  }

  @Test
  void customerWithoutSellerAccessIsRefusedEverywhere() {
    assertThatThrownBy(() -> service.list(CUSTOMER)).isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> service.add(CUSTOMER, new CreateQuickReplyRequest("hi")))
        .isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> service.delete(CUSTOMER, UUID.randomUUID()))
        .isInstanceOf(ProblemException.class);
    verify(repo, never()).insert(any(), anyLong(), any(), any());
    verify(repo, never()).list(anyLong());
    verify(repo, never()).delete(anyLong(), any());
  }

  @Test
  void csStaffSharesTheSellersList() {
    service.list(CS_STAFF);
    verify(repo).list(SELLER);
  }

  @Test
  void trimsAndSavesOwnReply() {
    var view = service.add(7L, new CreateQuickReplyRequest("  We will ship today.  "));

    assertThat(view.body()).isEqualTo("We will ship today.");
    verify(repo)
        .insert(
            any(UUID.class),
            eq(7L),
            eq("We will ship today."),
            eq(Instant.parse("2026-12-09T00:00:00Z")));
  }

  @Test
  void rejectsBlankReplyBeforeTouchingStorage() {
    assertThatThrownBy(() -> service.add(7L, new CreateQuickReplyRequest("   ")))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).insert(any(), anyLong(), any(), any());
  }

  @Test
  void refusesWhenSellerIsAtTheCap() {
    when(repo.count(7L)).thenReturn((long) QuickReplyService.MAX_REPLIES);

    assertThatThrownBy(() -> service.add(7L, new CreateQuickReplyRequest("hi")))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.code()).isEqualTo(QuickReplyService.LIMIT_REACHED));
    verify(repo, never()).insert(any(), anyLong(), any(), any());
  }

  @Test
  void deleteOfAnotherSellersReplyIsNotFound() {
    UUID id = UUID.randomUUID();
    when(repo.delete(SELLER, id)).thenReturn(0);

    assertThatThrownBy(() -> service.delete(SELLER, id)).isInstanceOf(ApiException.class);
  }
}
