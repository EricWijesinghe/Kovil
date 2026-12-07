package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovil.catalog.api.CatalogDtos.ApproveRequest;
import com.kovil.catalog.api.ProductApproved;
import com.kovil.shared.web.ApiException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class ProductReviewServiceTest {

  private static final UUID PID = UUID.randomUUID();

  private final ProductRepository products = mock(ProductRepository.class);
  private final ProductViews views = mock(ProductViews.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final ProductReviewService service = new ProductReviewService(products, views, events);

  @Test
  void staleVersionIsRejectedBeforeAnyWrite() {
    stubRow(ProductStatus.PENDING_REVIEW, 3L);

    assertThatThrownBy(() -> service.approve(PID, 7L, new ApproveRequest("2")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("Stale");
    verify(products, never()).setStatus(anyLong(), any(), any(), any());
    verifyNoInteractions(events);
  }

  @Test
  void approvePersistsLiveAndPublishesProductApproved() {
    stubRow(ProductStatus.PENDING_REVIEW, 3L);

    service.approve(PID, 7L, new ApproveRequest("3"));

    verify(products).setStatus(1L, ProductStatus.LIVE, null, 7L);
    verify(events).publishEvent(new ProductApproved(PID, 55L));
  }

  @Test
  void approvingANonPendingProductIsIllegal() {
    stubRow(ProductStatus.DRAFT, 3L);

    assertThatThrownBy(() -> service.approve(PID, 7L, new ApproveRequest("3")))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining("DRAFT -> LIVE");
    verifyNoInteractions(events);
  }

  private void stubRow(ProductStatus status, long version) {
    ProductRow row =
        new ProductRow(
            1L,
            PID,
            55L,
            9L,
            status,
            "Linen shirt",
            "",
            "Kovil",
            "regular",
            "KR",
            39_000L,
            null,
            version,
            null,
            "ko",
            Instant.now(),
            Instant.now());
    when(products.findByPublicId(PID, true)).thenReturn(Optional.of(row));
    when(products.findByPublicId(PID, false)).thenReturn(Optional.of(row));
  }
}
