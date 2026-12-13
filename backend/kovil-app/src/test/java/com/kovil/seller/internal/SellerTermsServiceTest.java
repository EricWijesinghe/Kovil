package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerTermsDtos.TermsConsentDraft;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.junit.jupiter.api.Test;

class SellerTermsServiceTest {

  private final SellerTermsRepository repo = mock(SellerTermsRepository.class);
  private final SellerTermsService service = new SellerTermsService(repo);

  @Test
  void reportsNotAcceptedWhenNoConsentRow() {
    when(repo.exists(42L, SellerTermsService.CURRENT_VERSION)).thenReturn(false);

    var view = service.get(42L);

    assertThat(view.termsVersion()).isEqualTo(SellerTermsService.CURRENT_VERSION);
    assertThat(view.accepted()).isFalse();
  }

  @Test
  void acceptCurrentVersionWithRequiredItemsStoresConsent() {
    service.accept(42L, new TermsConsentDraft(SellerTermsService.CURRENT_VERSION, true, false));

    verify(repo).insertIfAbsent(42L, SellerTermsService.CURRENT_VERSION, false);
  }

  @Test
  void optionalMarketingItemIsStoredWithConsent() {
    service.accept(42L, new TermsConsentDraft(SellerTermsService.CURRENT_VERSION, true, true));

    verify(repo).insertIfAbsent(42L, SellerTermsService.CURRENT_VERSION, true);
  }

  @Test
  void staleVersionIsValidationFailed() {
    assertRejected(new TermsConsentDraft("2020-01-seller-v0", true, true));
  }

  @Test
  void unagreedRequiredItemsAreValidationFailed() {
    assertRejected(new TermsConsentDraft(SellerTermsService.CURRENT_VERSION, false, true));
  }

  @Test
  void missingBodyIsValidationFailed() {
    assertRejected(null);
  }

  private void assertRejected(TermsConsentDraft draft) {
    assertThatThrownBy(() -> service.accept(42L, draft))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
    verify(repo, never()).insertIfAbsent(anyLong(), anyString(), anyBoolean());
  }
}
