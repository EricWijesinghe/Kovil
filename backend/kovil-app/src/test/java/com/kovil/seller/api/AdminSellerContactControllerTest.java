package com.kovil.seller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerStoreDtos.SellerContactView;
import com.kovil.seller.api.SellerStoreDtos.StoreSettingsView;
import com.kovil.seller.internal.StoreSettingsService;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AdminSellerContactControllerTest {

  @Test
  void returnsTheAlimtalkPhoneOfTheSeller() {
    StoreSettingsService settings = mock(StoreSettingsService.class);
    when(settings.get(anyLong()))
        .thenReturn(new StoreSettingsView("", "", 0, null, "", 0, "010-1234-5678", Instant.EPOCH));

    SellerContactView view = new AdminSellerContactController(settings).contact(42L);

    assertThat(view).isEqualTo(new SellerContactView(42L, "010-1234-5678"));
  }
}
