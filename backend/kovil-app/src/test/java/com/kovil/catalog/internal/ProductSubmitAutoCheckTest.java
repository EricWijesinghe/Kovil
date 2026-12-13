package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogDtos.SizeRow;
import com.kovil.catalog.api.ProductApproved;
import com.kovil.catalog.api.ProductValidationRule;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerWithdrawalApi;
import com.kovil.shared.web.ApiException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

class ProductSubmitAutoCheckTest {

  private static final long SELLER = 5L;
  private static final UUID PUBLIC_ID = UUID.fromString("0190a1b2-0000-7000-8000-000000000042");

  private final ProductRepository products = mock(ProductRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final ProductCategorizer categorizer = mock(ProductCategorizer.class);

  @Test
  void passingChecksGoLiveAndAnnounceApproval() {
    ProductSellerService service = service(List.of(input -> Optional.empty()));
    stubDraft();

    service.submit(SELLER, PUBLIC_ID);

    verify(products).setStatus(42L, ProductStatus.LIVE, null, null);
    verify(events).publishEvent(any(ProductApproved.class));
  }

  @Test
  void failingCheckRefusesWithViolationAndKeepsDraft() {
    ProductValidationRule failing = input -> Optional.of("LABEL_MISSING:ingredients");
    ProductSellerService service = service(List.of(failing));
    stubDraft();

    assertThatThrownBy(() -> service.submit(SELLER, PUBLIC_ID))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> {
              assertThat(e.code()).isEqualTo(CatalogErrors.AUTO_CHECK_FAILED);
              assertThat(e.getMessage()).isEqualTo("LABEL_MISSING:ingredients");
              assertThat(e.status()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
            });
    verify(products, never()).setStatus(anyLong(), any(), any(), any());
    verify(events, never()).publishEvent(any(ProductApproved.class));
  }

  @Test
  void draftWithoutOptionsOrImageReportsEveryMissingPartAndStaysDraft() {
    ProductSellerService service =
        service(
            List.of(
                new VariantRequiredRule(products),
                new ImageRequiredRule(products),
                new ProhibitedWordRule()));
    stubDraft();

    assertThatThrownBy(() -> service.submit(SELLER, PUBLIC_ID))
        .isInstanceOfSatisfying(
            ApiException.class,
            e -> assertThat(e.getMessage()).isEqualTo("MISSING_VARIANT,MISSING_IMAGE"));
    verify(products, never()).setStatus(anyLong(), any(), any(), any());
  }

  private ProductSellerService service(List<ProductValidationRule> rules) {
    SellerApi sellers = mock(SellerApi.class);
    when(sellers.isApprovedSeller(SELLER)).thenReturn(true);
    return new ProductSellerService(
        products,
        mock(CatalogQueryRepository.class),
        mock(ProductViews.class),
        sellers,
        events,
        categorizer,
        mock(InventoryApi.class),
        new ProductAutoApproval(rules),
        mock(ProductTranslationService.class),
        mock(SellerWithdrawalApi.class));
  }

  @Test
  void submitRefusesMeasurementsMissingShoulderOrSleeve() {
    ProductSellerService service = service(List.of(input -> Optional.empty()));
    stubDraft();
    when(products.sizeChart(42L))
        .thenReturn(List.of(new SizeRow("55", dec("56"), null, dec("58"), dec("48"), null)));

    assertThatThrownBy(() -> service.submit(SELLER, PUBLIC_ID))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.getMessage()).contains("sizeChart"));
    verify(products, never()).setStatus(anyLong(), any(), any(), any());
  }

  private static BigDecimal dec(String v) {
    return new BigDecimal(v);
  }

  private void stubDraft() {
    ProductRow draft =
        new ProductRow(
            42L,
            PUBLIC_ID,
            SELLER,
            9L,
            ProductStatus.DRAFT,
            "Serum",
            "",
            "Kovil",
            "regular",
            "KR",
            39000L,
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
    when(products.findOwned(eq(PUBLIC_ID), eq(SELLER))).thenReturn(Optional.of(draft));
    when(products.findByPublicId(eq(PUBLIC_ID), eq(false))).thenReturn(Optional.of(draft));
  }
}
