package com.kovil.user.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.user.api.UserDtos.PhoneUpdate;
import com.kovil.user.api.UserDtos.Profile;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;

class MeControllerPhoneTest {

  private static final UUID PUBLIC_ID = UUID.randomUUID();
  private static final String NEW_PHONE = "+821012345678";

  private final UserAccounts accounts = mock(UserAccounts.class);
  private final StepUpVerifier stepUp = mock(StepUpVerifier.class);
  private final MeController controller = new MeController(accounts, stepUp);
  private final Jwt jwt = mock(Jwt.class);

  @Test
  void phoneChangeWithoutFreshStepUpIsRefusedAndNothingChanges() {
    when(jwt.getSubject()).thenReturn(PUBLIC_ID.toString());
    when(accounts.require(PUBLIC_ID)).thenReturn(account());
    when(stepUp.consume(new Actor(7L, Set.of()), null)).thenReturn(false);

    assertThatThrownBy(() -> controller.changePhone(jwt, null, new PhoneUpdate(NEW_PHONE)))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.PRECONDITION_FAILED));
    verify(accounts, never()).changePhone(any(), any());
  }

  @Test
  void phoneChangeWithStepUpReturnsTheUpdatedProfile() {
    Profile updated = new Profile("Mia", "mia@example.com", NEW_PHONE, "EMAIL");
    when(jwt.getSubject()).thenReturn(PUBLIC_ID.toString());
    when(accounts.require(PUBLIC_ID)).thenReturn(account());
    when(stepUp.consume(new Actor(7L, Set.of()), "tok")).thenReturn(true);
    when(accounts.changePhone(PUBLIC_ID, NEW_PHONE)).thenReturn(updated);

    assertThat(controller.changePhone(jwt, "tok", new PhoneUpdate(NEW_PHONE))).isEqualTo(updated);
  }

  private static UserAccount account() {
    return new UserAccount(7L, PUBLIC_ID, "Mia", "en", UserStatus.ACTIVE, Set.of());
  }
}
