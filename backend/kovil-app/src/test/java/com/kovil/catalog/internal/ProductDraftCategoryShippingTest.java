package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogDtos.ProductPatch;
import com.kovil.catalog.api.CatalogDtos.ShippingOptions;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerWithdrawalApi;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ProductDraftCategoryShippingTest {

  private static final long SELLER = 7L;
  private static final long OLD_CATEGORY = 2L;

  private final ProductRepository products = mock(ProductRepository.class);
  private final CatalogQueryRepository queries = mock(CatalogQueryRepository.class);
  private final UUID publicId = UUID.randomUUID();
  private ProductRow row;
  private ProductSellerService service;

  @BeforeEach
  void setUp() {
    row = row(publicId);
    when(products.findOwned(publicId, SELLER)).thenReturn(Optional.of(row));
    when(products.findByPublicId(publicId, false)).thenReturn(Optional.of(row));
    service =
        new ProductSellerService(
            products,
            queries,
            mock(ProductViews.class),
            mock(SellerApi.class),
            mock(ApplicationEventPublisher.class),
            mock(ProductCategorizer.class),
            mock(InventoryApi.class),
            mock(ProductAutoApproval.class),
            mock(ProductTranslationService.class),
            mock(SellerWithdrawalApi.class));
  }

  @Test
  void draftMovesToAnotherCategory() {
    UUID newCategory = UUID.randomUUID();
    when(queries.categoryIdByPublicId(newCategory)).thenReturn(Optional.of(9L));

    service.update(SELLER, publicId, patch(newCategory, null));

    verify(products).updateFields(eq(row.id()), any(), eq(9L));
  }

  @Test
  void unknownCategoryIsRejectedBeforeAnyWrite() {
    UUID unknown = UUID.randomUUID();
    when(queries.categoryIdByPublicId(unknown)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.update(SELLER, publicId, patch(unknown, null)))
        .isInstanceOf(ApiException.class);
    verify(products, never()).updateFields(anyLong(), any(), anyLong());
  }

  @Test
  void shippingIsSavedOnlyWhenSent() {
    ShippingOptions options = new ShippingOptions(4, 0L);

    service.update(SELLER, publicId, patch(null, options));
    service.update(SELLER, publicId, patch(null, null));

    verify(products, times(2)).updateFields(eq(row.id()), any(), eq(OLD_CATEGORY));
    verify(products).updateShipping(row.id(), options);
  }

  private static ProductPatch patch(UUID categoryId, ShippingOptions shipping) {
    return new ProductPatch(
        null, null, null, null, null, null, null, null, null, null, categoryId, shipping);
  }

  private static ProductRow row(UUID publicId) {
    return new ProductRow(
        1L,
        publicId,
        SELLER,
        OLD_CATEGORY,
        ProductStatus.DRAFT,
        "Linen shirt",
        "",
        "Brand",
        "slim",
        "KR",
        10_000L,
        null,
        1L,
        null,
        "ko",
        null,
        Instant.EPOCH,
        null,
        Instant.EPOCH,
        null);
  }
}
