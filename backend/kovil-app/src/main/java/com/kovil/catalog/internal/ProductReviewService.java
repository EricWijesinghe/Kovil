package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ApproveRequest;
import com.kovil.catalog.api.CatalogDtos.ReviewDetail;
import com.kovil.catalog.api.CatalogDtos.ReviewItem;
import com.kovil.catalog.api.CatalogDtos.ReviewTabCounts;
import com.kovil.catalog.api.CatalogDtos.TakedownRequest;
import com.kovil.catalog.api.ProductApproved;
import com.kovil.catalog.api.ProductTakenDown;
import com.kovil.catalog.api.TakedownReason;
import com.kovil.seller.api.SellerWithdrawalApi;
import com.kovil.shared.web.CursorPage;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff review queue. Approve publishes ProductApproved in the same transaction. */
@Service
public class ProductReviewService {

  private static final int MAX_REASON = 500;
  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  /** No user has this id, so an unknown seller filter matches nothing instead of everything. */
  private static final long UNKNOWN_SELLER = -1L;

  private final ProductRepository products;
  private final ProductViews views;
  private final ApplicationEventPublisher events;
  private final SellerWithdrawalApi withdrawals;

  ProductReviewService(
      ProductRepository products,
      ProductViews views,
      ApplicationEventPublisher events,
      SellerWithdrawalApi withdrawals) {
    this.products = products;
    this.views = views;
    this.events = events;
    this.withdrawals = withdrawals;
  }

  /**
   * Pending queue, or with {@code day} (Asia/Seoul) the registered or, if {@code edited}, the
   * edited-that-day list.
   */
  @Transactional(readOnly = true)
  public CursorPage<ReviewItem> queue(String cursor, int size, LocalDate day, boolean edited) {
    return queue(cursor, size, day, edited, ReviewFilter.NONE);
  }

  /** {@link #queue} narrowed by category subtree and/or seller (a-today filters). */
  @Transactional(readOnly = true)
  public CursorPage<ReviewItem> queue(
      String cursor, int size, LocalDate day, boolean edited, String categorySlug, UUID seller) {
    Long sellerUserId = null;
    if (seller != null) {
      sellerUserId = views.sellerUserIdOf(seller).orElse(UNKNOWN_SELLER);
    }
    return queue(
        cursor, size, day, edited, new ReviewFilter(blankToNull(categorySlug), sellerUserId));
  }

  private CursorPage<ReviewItem> queue(
      String cursor, int size, LocalDate day, boolean edited, ReviewFilter filter) {
    Instant from = day == null ? null : day.atStartOfDay(SEOUL).toInstant();
    Instant to = day == null ? null : day.plusDays(1).atStartOfDay(SEOUL).toInstant();
    List<ProductRow> rows =
        products.pageReview(CatalogCursor.decode(cursor), size + 1, from, to, edited, filter);
    CursorPage<ProductRow> page =
        CursorPage.of(
            rows, size, r -> new CatalogCursor(r.submittedAt().toString(), r.id()).position());
    return new CursorPage<>(
        page.items().stream().map(views::reviewItem).toList(), page.nextCursor());
  }

  /** Tab counts for the day: registered, edited, and products with an open report. */
  @Transactional(readOnly = true)
  public ReviewTabCounts counts(LocalDate day) {
    LocalDate target = day == null ? LocalDate.now(SEOUL) : day;
    Instant from = target.atStartOfDay(SEOUL).toInstant();
    Instant to = target.plusDays(1).atStartOfDay(SEOUL).toInstant();
    return new ReviewTabCounts(
        products.countReviewWindow(from, to, false),
        products.countReviewWindow(from, to, true),
        products.countOpenProductReports());
  }

  /** Products submitted on one Seoul day (default today), any review state except drafts. */
  @Transactional(readOnly = true)
  public CursorPage<ReviewItem> registeredOn(LocalDate day, String cursor, int size) {
    LocalDate seoulDay = day == null ? LocalDate.now(SEOUL) : day;
    Instant from = seoulDay.atStartOfDay(SEOUL).toInstant();
    Instant to = seoulDay.plusDays(1).atStartOfDay(SEOUL).toInstant();
    List<ProductRow> rows =
        products.pageReview(
            CatalogCursor.decode(cursor), size + 1, from, to, false, ReviewFilter.NONE);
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
    if (withdrawals.hasFiledWithdrawal(row.sellerUserId())) {
      throw CatalogErrors.withdrawalFiled();
    }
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

  /**
   * Post-hoc takedown of a LIVE or PAUSED product. The coded reason is mandatory; OTHER needs a
   * memo.
   */
  @Transactional
  public ReviewDetail takeDown(UUID publicId, long reviewerId, TakedownRequest body) {
    TakedownReason reason = body == null ? null : body.reason();
    String memo = body == null || body.memo() == null ? "" : body.memo().strip();
    if (reason == null
        || memo.length() > MAX_REASON
        || (reason == TakedownReason.OTHER && memo.isEmpty())) {
      throw CatalogErrors.invalid("reason");
    }
    ProductRow row = find(publicId, true);
    row.status().moveTo(ProductStatus.TAKEN_DOWN);
    products.setTakedown(row.id(), reason.name(), memo.isEmpty() ? null : memo, reviewerId);
    events.publishEvent(new ProductTakenDown(publicId, row.sellerUserId(), row.title(), reason));
    return views.reviewDetail(find(publicId, false));
  }

  /** Trust-upheld takedown. A product already taken down by an earlier report is left as is. */
  @Transactional
  public void takeDownFromReport(UUID publicId, long reviewerId, TakedownRequest body) {
    if (find(publicId, true).status() == ProductStatus.TAKEN_DOWN) {
      return;
    }
    takeDown(publicId, reviewerId, body);
  }

  private ProductRow find(UUID publicId, boolean lock) {
    return products.findByPublicId(publicId, lock).orElseThrow(CatalogErrors::notFound);
  }

  private static String blankToNull(String s) {
    return s == null || s.isBlank() ? null : s.trim();
  }
}
