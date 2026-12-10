package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.inventory.api.InventoryApi;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerWithdrawalApi;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

/** A seller who filed to leave cannot put a product back on sale (S-35). */
class ProductSellerWithdrawalGuardTest {

  private static final long SELLER = 7L;

  private final ProductRepository products = mock(ProductRepository.class);
  private final SellerWithdrawalApi withdrawals = mock(SellerWithdrawalApi.class);
  private final ProductSellerService service =
      new ProductSellerService(
          products,
          mock(CatalogQueryRepository.class),
          mock(ProductViews.class),
          mock(SellerApi.class),
          mock(ApplicationEventPublisher.class),
          mock(ProductCategorizer.class),
          mock(InventoryApi.class),
          mock(ProductAutoApproval.class),
          mock(ProductTranslationService.class),
          withdrawals);

  @Test
  void resumeSaleIsRefusedWhileTheSellerIsLeaving() {
    when(withdrawals.hasFiledWithdrawal(SELLER)).thenReturn(true);
    UUID publicId = UUID.randomUUID();

    assertBlocked(() -> service.resumeSale(SELLER, publicId));
    verifyNoInteractions(products);
  }

  @Test
  void submitIsRefusedWhileTheSellerIsLeaving() {
    when(withdrawals.hasFiledWithdrawal(SELLER)).thenReturn(true);
    UUID publicId = UUID.randomUUID();

    assertBlocked(() -> service.submit(SELLER, publicId));
    verifyNoInteractions(products);
  }

  private static void assertBlocked(Runnable call) {
    assertThatThrownBy(call::run)
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.WITHDRAWAL_BLOCKED);
  }
}
