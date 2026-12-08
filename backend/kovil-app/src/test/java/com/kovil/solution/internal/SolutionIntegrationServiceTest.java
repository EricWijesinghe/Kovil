package com.kovil.solution.internal;

import static com.kovil.shared.security.Permissions.SELLER_PRODUCTS_WRITE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.shared.error.ProblemException;
import com.kovil.solution.api.SolutionDtos.IntegrationView;
import com.kovil.solution.api.SolutionDtos.IssuedApiKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class SolutionIntegrationServiceTest {

  private static final long ACTOR = 7L;
  private static final long SELLER = 42L;

  private SolutionIntegrationRepository repo;
  private SellerAccessGuard access;
  private SolutionIntegrationService service;

  @BeforeEach
  void setUp() {
    repo = mock(SolutionIntegrationRepository.class);
    access = mock(SellerAccessGuard.class);
    service = new SolutionIntegrationService(repo, access);
    when(access.requireSeller(ACTOR, SELLER_PRODUCTS_WRITE)).thenReturn(SELLER);
  }

  @Test
  void issueStoresOnlyTheHashAndReturnsPlaintextOnce() {
    IssuedApiKey issued = service.issueApiKey(ACTOR, " ERP Pro ");

    verify(repo)
        .upsertConnected(
            eq(SELLER),
            eq("ERP Pro"),
            eq(SolutionKeys.hash(issued.apiKey())),
            eq(issued.apiKeyPrefix()));
    assertThat(issued.apiKey()).startsWith(SolutionKeys.PREFIX);
    assertThat(issued.apiKeyPrefix()).isEqualTo(issued.apiKey().substring(0, 8));
  }

  @Test
  void issueRejectsBlankOrOverlongNameBeforeWriting() {
    assertThatThrownBy(() -> service.issueApiKey(ACTOR, "   "))
        .isInstanceOf(ProblemException.class);
    assertThatThrownBy(() -> service.issueApiKey(ACTOR, "x".repeat(81)))
        .isInstanceOf(ProblemException.class);
    verify(repo, never()).upsertConnected(anyLong(), anyString(), anyString(), anyString());
  }

  @Test
  void callersWithoutProductPermissionAreRejectedBeforeAnyRead() {
    when(access.requireSeller(ACTOR, SELLER_PRODUCTS_WRITE))
        .thenThrow(ProblemException.forbidden("seller permission required"));

    assertThatThrownBy(() -> service.status(ACTOR)).isInstanceOf(ProblemException.class);
    verify(repo, never()).find(anyLong());
  }

  @Test
  void statusIsNotConnectedWhenNoRowExists() {
    when(repo.find(SELLER)).thenReturn(java.util.Optional.empty());

    IntegrationView view = service.status(ACTOR);

    assertThat(view.status()).isEqualTo("NOT_CONNECTED");
    assertThat(view.metrics().products()).isZero();
  }

  @Test
  void disconnectWithoutActiveConnectionIsNotFound() {
    when(repo.disconnect(SELLER)).thenReturn(false);

    assertThatThrownBy(() -> service.disconnect(ACTOR))
        .isInstanceOfSatisfying(
            ProblemException.class,
            e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  @Test
  void disconnectCallsRepositoryForCallersSeller() {
    when(repo.disconnect(SELLER)).thenReturn(true);

    service.disconnect(ACTOR);

    verify(repo).disconnect(SELLER);
  }
}
