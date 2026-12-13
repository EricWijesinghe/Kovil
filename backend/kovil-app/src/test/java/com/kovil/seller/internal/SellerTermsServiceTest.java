package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerDtos.TermsAgreement;
import com.kovil.seller.internal.SellerTermsRepository.Agreement;
import com.kovil.shared.web.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SellerTermsServiceTest {

  private static final long SELLER = 5L;

  private SellerRepository sellers;
  private SellerTermsRepository terms;
  private SellerTermsService service;

  @BeforeEach
  void setUp() {
    sellers = mock(SellerRepository.class);
    terms = mock(SellerTermsRepository.class);
    service = new SellerTermsService(sellers, terms);
    when(sellers.profileExistsForUser(SELLER)).thenReturn(true);
  }

  @Test
  void neverAgreedSellerMustAgreeBeforeFirstLogin() {
    when(terms.find(SELLER)).thenReturn(Optional.empty());

    var status = service.status(SELLER);

    assertThat(status.agreed()).isFalse();
    assertThat(status.termsVersion()).isEqualTo(SellerTerms.TERMS_VERSION);
    assertThat(status.feeNoticeVersion()).isEqualTo(SellerTerms.FEE_NOTICE_VERSION);
  }

  @Test
  void agreementToCurrentVersionsIsRecorded() {
    when(terms.find(SELLER)).thenReturn(Optional.empty());

    service.agree(
        SELLER, new TermsAgreement(SellerTerms.TERMS_VERSION, SellerTerms.FEE_NOTICE_VERSION));

    verify(terms)
        .upsert(SELLER, new Agreement(SellerTerms.TERMS_VERSION, SellerTerms.FEE_NOTICE_VERSION));
  }

  @Test
  void staleTermsVersionIsRefusedAndNothingRecorded() {
    assertThatThrownBy(
            () -> service.agree(SELLER, new TermsAgreement("0.9", SellerTerms.FEE_NOTICE_VERSION)))
        .isInstanceOf(ApiException.class)
        .satisfies(e -> assertThat(((ApiException) e).code()).isEqualTo(SellerErrors.TERMS_STALE));
    verify(terms, never()).upsert(anyLong(), any());
  }

  @Test
  void agreementOlderThanCurrentFeeNoticeIsNotCountedAsAgreed() {
    when(terms.find(SELLER))
        .thenReturn(Optional.of(new Agreement(SellerTerms.TERMS_VERSION, "0.1")));

    assertThat(service.status(SELLER).agreed()).isFalse();
  }

  @Test
  void nonSellerCannotReadOrAgree() {
    when(sellers.profileExistsForUser(9L)).thenReturn(false);

    assertThatThrownBy(() -> service.status(9L)).isInstanceOf(ApiException.class);
    assertThatThrownBy(
            () ->
                service.agree(
                    9L,
                    new TermsAgreement(SellerTerms.TERMS_VERSION, SellerTerms.FEE_NOTICE_VERSION)))
        .isInstanceOf(ApiException.class);
  }
}
