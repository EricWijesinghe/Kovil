package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogDtos.PricePatch;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerWithdrawalApi;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ProductSellerServicePriceLockTest {

  private static final long SELLER = 7L;

  @Test
  void priceEditIsRejectedWhileDiscountLocksThePrice() {
    ProductRepository products = mock(ProductRepository.class);
    UUID publicId = UUID.randomUUID();
    ProductRow live = liveRow(publicId);
    when(products.findOwned(publicId, SELLER)).thenReturn(Optional.of(live));
    when(products.isPriceLocked(live.id())).thenReturn(true);
    ProductSellerService service = serviceWith(products);

    assertThatThrownBy(() -> service.updatePrice(SELLER, publicId, new PricePatch(9_000L, null)))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.status().value()).isEqualTo(409);
              assertThat(e.code()).isEqualTo("PRICE_LOCKED");
            });
    verify(products, never()).updateFields(anyLong(), any(), anyLong());
  }

  private static ProductRow liveRow(UUID publicId) {
    return new ProductRow(
        1L,
        publicId,
        SELLER,
        2L,
        ProductStatus.LIVE,
        "Linen shirt",
        "",
        "",
        "",
        "KR",
        10_000L,
        null,
        1L,
        null,
        "ko",
        null,
        Instant.EPOCH,
        null,
        null,
        Instant.EPOCH,
        null);
  }

  private static ProductSellerService serviceWith(ProductRepository products) {
    return new ProductSellerService(
        products,
        mock(CatalogQueryRepository.class),
        mock(ProductViews.class),
        mock(SellerApi.class),
        mock(ApplicationEventPublisher.class),
        mock(ProductCategorizer.class),
        mock(InventoryApi.class),
        mock(ProductAutoApproval.class),
        mock(ProductTranslationService.class),
        mock(SellerWithdrawalApi.class));
  }
}
