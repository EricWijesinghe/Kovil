package com.kovil.privacy.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.privacy.api.PrivacyDtos.DeletionRequest;
import com.kovil.privacy.internal.AcceptanceService;
import com.kovil.privacy.internal.DeletionService;
import com.kovil.privacy.internal.ExportService;
import com.kovil.privacy.internal.PolicyService;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

class PrivacyControllerDeletionTest {

  private static final UUID PUBLIC_ID = UUID.fromString("0190a000-0000-7000-8000-000000000001");

  private final UserAccounts accounts = mock(UserAccounts.class);
  private final DeletionService deletion = mock(DeletionService.class);
  private final StepUpVerifier stepUp = mock(StepUpVerifier.class);
  private final PrivacyController controller =
      new PrivacyController(
          accounts,
          mock(PolicyService.class),
          mock(AcceptanceService.class),
          deletion,
          mock(ExportService.class),
          stepUp);
  private final Jwt jwt = mock(Jwt.class);

  @Test
  void deletionWithoutStepUpTokenIsRefusedAndNothingIsDeleted() {
    when(jwt.getSubject()).thenReturn(PUBLIC_ID.toString());
    when(accounts.require(PUBLIC_ID)).thenReturn(account(7L));
    when(stepUp.consume(any(), eq(null))).thenReturn(false);

    assertThatThrownBy(() -> controller.delete(jwt, null, new DeletionRequest(true, null)))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.PRECONDITION_FAILED));
    verify(deletion, never()).request(anyLong(), any());
  }

  @Test
  void deletionWithFreshStepUpTokenIsBoundToCaller() {
    when(jwt.getSubject()).thenReturn(PUBLIC_ID.toString());
    when(accounts.require(PUBLIC_ID)).thenReturn(account(7L));
    when(stepUp.consume(new Actor(7L, Set.of()), "tok")).thenReturn(true);

    controller.delete(jwt, "tok", new DeletionRequest(true, null));

    verify(deletion).request(7L, null);
  }

  private static UserAccount account(long id) {
    return new UserAccount(id, PUBLIC_ID, "", "en", null, Set.of());
  }
}
