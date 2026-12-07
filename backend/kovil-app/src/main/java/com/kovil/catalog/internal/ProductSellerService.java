package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ProductDraft;
import com.kovil.catalog.api.CatalogDtos.ProductPatch;
import com.kovil.catalog.api.CatalogDtos.SellerProduct;
import com.kovil.catalog.api.ProductPriceChanged;
import com.kovil.seller.api.SellerApi;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.CursorPage;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seller-side product commands. Ownership is enforced on every call (404 for other sellers' rows).
 */
@Service
public class ProductSellerService {

  private final ProductRepository products;
  private final CatalogQueryRepository queries;
  private final ProductViews views;
  private final SellerApi sellers;
  private final ApplicationEventPublisher events;
  private final ProductCategorizer categorizer;

  ProductSellerService(
      ProductRepository products,
      CatalogQueryRepository queries,
      ProductViews views,
      SellerApi sellers,
      ApplicationEventPublisher events,
      ProductCategorizer categorizer) {
    this.products = products;
    this.queries = queries;
    this.views = views;
    this.sellers = sellers;
    this.events = events;
    this.categorizer = categorizer;
  }

  @Transactional
  public SellerProduct create(long sellerUserId, ProductDraft draft) {
    requireSeller(sellerUserId);
    ProductDraftValidator.validateDraft(draft);
    long categoryId =
        queries
            .categoryIdByPublicId(draft.categoryId())
            .orElseThrow(() -> CatalogErrors.invalid("categoryId"));
    UUID publicId = Ids.newUuidV7();
    long id = products.insert(publicId, sellerUserId, categoryId, input(draft));
    products.replaceVariants(id, draft.variants());
    products.replaceSizeChart(id, orEmpty(draft.sizeChart()));
    products.replaceImages(id, orEmpty(draft.images()));
    return views.sellerProduct(reload(publicId));
  }

  @Transactional(readOnly = true)
  public CursorPage<SellerProduct> list(long sellerUserId, String cursor, int size) {
    CatalogCursor after = CatalogCursor.decode(cursor);
    long afterId = after == null ? 0L : after.id();
    List<ProductRow> rows = products.pageBySeller(sellerUserId, afterId, size + 1);
    CursorPage<ProductRow> page =
        CursorPage.of(rows, size, r -> new CatalogCursor("", r.id()).position());
    return new CursorPage<>(
        page.items().stream().map(views::sellerProduct).toList(), page.nextCursor());
  }

  @Transactional(readOnly = true)
  public SellerProduct get(long sellerUserId, UUID publicId) {
    return views.sellerProduct(owned(publicId, sellerUserId));
  }

  @Transactional
  public SellerProduct update(long sellerUserId, UUID publicId, ProductPatch patch) {
    ProductRow row = owned(publicId, sellerUserId);
    if (!row.status().isSellerEditable()) {
      throw CatalogErrors.illegalTransition(row.status().name(), "EDIT");
    }
    ProductDraftValidator.validatePatch(patch, row.priceKrw(), row.compareAtKrw());
    products.updateFields(row.id(), merge(row, patch), row.categoryId());
    publishPriceChange(row, patch);
    if (patch.variants() != null) {
      products.replaceVariants(row.id(), patch.variants());
    }
    return views.sellerProduct(reload(publicId));
  }

  private void publishPriceChange(ProductRow row, ProductPatch patch) {
    if (patch.priceKrw() != null && patch.priceKrw() != row.priceKrw()) {
      events.publishEvent(
          new ProductPriceChanged(row.publicId(), row.priceKrw(), patch.priceKrw()));
    }
  }

  @Transactional
  public void delete(long sellerUserId, UUID publicId) {
    ProductRow row = owned(publicId, sellerUserId);
    if (row.status() != ProductStatus.DRAFT) {
      throw CatalogErrors.illegalTransition(row.status().name(), "DELETE");
    }
    products.delete(row.id());
  }

  @Transactional
  public SellerProduct submit(long sellerUserId, UUID publicId) {
    ProductRow row = owned(publicId, sellerUserId);
    ProductStatus next = row.status().moveTo(ProductStatus.PENDING_REVIEW);
    products.setStatus(row.id(), next, null, null);
    categorizer.suggest(row.id(), row.title(), row.description());
    return views.sellerProduct(reload(publicId));
  }

  private void requireSeller(long sellerUserId) {
    if (!sellers.isApprovedSeller(sellerUserId)) {
      throw CatalogErrors.forbidden();
    }
  }

  private ProductRow owned(UUID publicId, long sellerUserId) {
    return products.findOwned(publicId, sellerUserId).orElseThrow(CatalogErrors::notFound);
  }

  private ProductRow reload(UUID publicId) {
    return products.findByPublicId(publicId, false).orElseThrow(CatalogErrors::notFound);
  }

  static ProductRepository.ProductRowInput input(ProductDraft d) {
    return new ProductRepository.ProductRowInput(
        d.title(),
        orEmpty(d.description()),
        orEmpty(d.brand()),
        d.fit(),
        d.originCountry(),
        d.priceKrw(),
        d.compareAtKrw());
  }

  private static ProductRepository.ProductRowInput merge(ProductRow row, ProductPatch p) {
    return new ProductRepository.ProductRowInput(
        p.title() != null ? p.title() : row.title(),
        p.description() != null ? p.description() : row.description(),
        row.brand(),
        row.fit(),
        row.originCountry(),
        p.priceKrw() != null ? p.priceKrw() : row.priceKrw(),
        p.compareAtKrw() != null ? p.compareAtKrw() : row.compareAtKrw());
  }

  private static <T> List<T> orEmpty(List<T> values) {
    return values == null ? List.of() : values;
  }

  private static String orEmpty(String value) {
    return value == null ? "" : value;
  }
}
