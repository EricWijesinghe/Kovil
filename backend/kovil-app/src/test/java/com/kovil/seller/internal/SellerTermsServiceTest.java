package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerDtos.TermsAgreement;
import com.kovil.seller.api.SellerDtos.TermsStatus;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerTermsServiceTest {

  private static final long USER = 7L;
  private final SellerRepository repo = mock(SellerRepository.class);
  private final SellerService service =
      new SellerService(repo, mock(SellerCrypto.class), mock(ApplicationEventPublisher.class));

  @Test
  void agreeingStoresCurrentVersionsAndReturnsAgreedStatus() {
    Instant at = Instant.parse("2026-12-09T01:00:00Z");
    when(repo.profileExistsForUser(USER)).thenReturn(true);
    when(repo.findTermsAgreedAt(USER, SellerTerms.TERMS_VERSION, SellerTerms.FEE_NOTICE_VERSION))
        .thenReturn(Optional.of(at));

    TermsStatus status = service.agreeTerms(USER, accepted(true));

    verify(repo)
        .upsertTermsAgreement(
            USER, SellerTerms.TERMS_VERSION, SellerTerms.FEE_NOTICE_VERSION, true);
    assertThat(status.agreed()).isTrue();
    assertThat(status.agreedAt()).isEqualTo(at);
  }

  @Test
  void missingRequiredClauseWritesNothing() {
    when(repo.profileExistsForUser(USER)).thenReturn(true);
    TermsAgreement body =
        new TermsAgreement(
            SellerTerms.TERMS_VERSION, SellerTerms.FEE_NOTICE_VERSION, true, false, true, false);

    assertThatThrownBy(() -> service.agreeTerms(USER, body)).isInstanceOf(ApiException.class);
    verify(repo, never()).upsertTermsAgreement(anyLong(), any(), any(), eq(false));
  }

  @Test
  void nonSellerCannotReadOrAgreeToTerms() {
    when(repo.profileExistsForUser(USER)).thenReturn(false);

    assertThatThrownBy(() -> service.termsStatus(USER)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.agreeTerms(USER, accepted(true)))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).upsertTermsAgreement(anyLong(), any(), any(), anyBoolean());
  }

  @Test
  void notYetAgreedReportsNullAgreedAt() {
    when(repo.profileExistsForUser(USER)).thenReturn(true);
    when(repo.findTermsAgreedAt(USER, SellerTerms.TERMS_VERSION, SellerTerms.FEE_NOTICE_VERSION))
        .thenReturn(Optional.empty());

    TermsStatus status = service.termsStatus(USER);

    assertThat(status.agreed()).isFalse();
    assertThat(status.agreedAt()).isNull();
  }

  private static TermsAgreement accepted(boolean marketing) {
    return new TermsAgreement(
        SellerTerms.TERMS_VERSION, SellerTerms.FEE_NOTICE_VERSION, true, true, true, marketing);
  }
}
