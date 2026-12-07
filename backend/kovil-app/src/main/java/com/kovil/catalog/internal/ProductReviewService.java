package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ApproveRequest;
import com.kovil.catalog.api.CatalogDtos.ReviewDetail;
import com.kovil.catalog.api.CatalogDtos.ReviewItem;
import com.kovil.catalog.api.ProductApproved;
import com.kovil.shared.web.CursorPage;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff review queue. Approve publishes ProductApproved in the same transaction. */
@Service
public class ProductReviewService {

  private static final int MAX_REASON = 500;

  private final ProductRepository products;
  private final ProductViews views;
  private final ApplicationEventPublisher events;

  ProductReviewService(
      ProductRepository products, ProductViews views, ApplicationEventPublisher events) {
    this.products = products;
    this.views = views;
    this.events = events;
  }

  @Transactional(readOnly = true)
  public CursorPage<ReviewItem> queue(String cursor, int size) {
    List<ProductRow> rows = products.pageReview(CatalogCursor.decode(cursor), size + 1);
    CursorPage<ProductRow> page =
        CursorPage.of(
            rows, size, r -> new CatalogCursor(r.submittedAt().toString(), r.id()).position());
    return new CursorPage<>(
        page.items().stream().map(views::reviewItem).toList(), page.nextCursor());
  }

  @Transactional(readOnly = true)
  public ReviewDetail detail(UUID publicId) {
    return views.reviewDetail(find(publicId, false));
  }

  @Transactional
  public ReviewDetail approve(UUID publicId, long reviewerId, ApproveRequest body) {
    ProductRow row = find(publicId, true);
    ProductStatus next = row.status().moveTo(ProductStatus.LIVE);
    if (body == null
        || body.version() == null
        || !body.version().equals(String.valueOf(row.version()))) {
      throw CatalogErrors.versionConflict();
    }
    products.setStatus(row.id(), next, null, reviewerId);
    events.publishEvent(new ProductApproved(publicId, row.sellerUserId()));
    return views.reviewDetail(find(publicId, false));
  }

  @Transactional
  public ReviewDetail reject(UUID publicId, long reviewerId, String rawReason) {
    String reason = rawReason == null ? "" : rawReason.strip();
    if (reason.isEmpty() || reason.length() > MAX_REASON) {
      throw CatalogErrors.invalid("reason");
    }
    ProductRow row = find(publicId, true);
    ProductStatus next = row.status().moveTo(ProductStatus.REJECTED);
    products.setStatus(row.id(), next, reason, reviewerId);
    return views.reviewDetail(find(publicId, false));
  }

  private ProductRow find(UUID publicId, boolean lock) {
    return products.findByPublicId(publicId, lock).orElseThrow(CatalogErrors::notFound);
  }
}
