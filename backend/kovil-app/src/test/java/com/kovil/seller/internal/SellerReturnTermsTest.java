package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerReturnTerms;
import com.kovil.seller.api.SellerStoreDtos.StoreSettingsView;
import com.kovil.trust.api.TrustStatus;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class SellerReturnTermsTest {

  @Test
  void returnTermsComeFromStoreSettings() {
    StoreSettingsRepository store = mock(StoreSettingsRepository.class);
    when(store.find(anyLong()))
        .thenReturn(
            Optional.of(new StoreSettingsView("", "", 0L, null, "서울 중구 1", 2_500L, "", 2, null)));
    SellerService service =
        new SellerService(
            mock(SellerRepository.class),
            mock(SellerCrypto.class),
            mock(ApplicationEventPublisher.class),
            mock(TrustStatus.class),
            store,
            mock(com.kovil.audit.AuditWriter.class));

    assertThat(service.returnTermsOf(1L)).contains(new SellerReturnTerms("서울 중구 1", 2_500L));
  }

  @Test
  void noStoreSettingsMeansNoTerms() {
    StoreSettingsRepository store = mock(StoreSettingsRepository.class);
    when(store.find(anyLong())).thenReturn(Optional.empty());
    SellerService service =
        new SellerService(
            mock(SellerRepository.class),
            mock(SellerCrypto.class),
            mock(ApplicationEventPublisher.class),
            mock(TrustStatus.class),
            store,
            mock(com.kovil.audit.AuditWriter.class));

    assertThat(service.returnTermsOf(1L)).isEmpty();
  }
}
