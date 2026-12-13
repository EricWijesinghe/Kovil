package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogDtos.ProductPatch;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerWithdrawalApi;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class ProductSellerServiceBrandFitTest {

  private static final long SELLER = 7L;

  @Test
  void brandOnlyPatchUpdatesBrandAndKeepsFit() {
    ProductRepository.ProductRowInput saved = updateWith(patch("Acme", null));

    assertThat(saved.brand()).isEqualTo("Acme");
    assertThat(saved.fit()).isEqualTo("slim");
  }

  @Test
  void fitOnlyPatchUpdatesFitAndKeepsBrand() {
    ProductRepository.ProductRowInput saved = updateWith(patch(null, "relaxed"));

    assertThat(saved.fit()).isEqualTo("relaxed");
    assertThat(saved.brand()).isEqualTo("OldBrand");
  }

  @Test
  void patchWithoutBrandOrFitKeepsBoth() {
    ProductRepository.ProductRowInput saved = updateWith(patch(null, null));

    assertThat(saved.brand()).isEqualTo("OldBrand");
    assertThat(saved.fit()).isEqualTo("slim");
  }

  @Test
  void invalidFitIsRejectedWithValidationFailed() {
    ProductRepository products = mock(ProductRepository.class);
    UUID publicId = UUID.randomUUID();
    ProductRow row = row(publicId);
    when(products.findOwned(publicId, SELLER)).thenReturn(Optional.of(row));
    ProductSellerService service = serviceWith(products);

    assertThatThrownBy(() -> service.update(SELLER, publicId, patch(null, "tight")))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo("VALIDATION_FAILED"));
    verify(products, never()).updateFields(eq(row.id()), any(), eq(row.categoryId()));
  }

  private static ProductRepository.ProductRowInput updateWith(ProductPatch patch) {
    ProductRepository products = mock(ProductRepository.class);
    UUID publicId = UUID.randomUUID();
    ProductRow row = row(publicId);
    when(products.findOwned(publicId, SELLER)).thenReturn(Optional.of(row));
    when(products.findByPublicId(publicId, false)).thenReturn(Optional.of(row));
    serviceWith(products).update(SELLER, publicId, patch);
    ArgumentCaptor<ProductRepository.ProductRowInput> captor =
        ArgumentCaptor.forClass(ProductRepository.ProductRowInput.class);
    verify(products).updateFields(eq(row.id()), captor.capture(), eq(row.categoryId()));
    return captor.getValue();
  }

  private static ProductPatch patch(String brand, String fit) {
    return new ProductPatch(null, null, null, null, null, null, null, null, brand, fit, null);
  }

  private static ProductRow row(UUID publicId) {
    return new ProductRow(
        1L,
        publicId,
        SELLER,
        2L,
        ProductStatus.DRAFT,
        "Linen shirt",
        "",
        "OldBrand",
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
