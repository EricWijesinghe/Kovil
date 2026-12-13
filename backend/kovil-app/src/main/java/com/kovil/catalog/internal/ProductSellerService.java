package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ColorChoice;
import com.kovil.catalog.api.CatalogDtos.PricePatch;
import com.kovil.catalog.api.CatalogDtos.ProductDraft;
import com.kovil.catalog.api.CatalogDtos.ProductPatch;
import com.kovil.catalog.api.CatalogDtos.SellerProduct;
import com.kovil.catalog.api.CatalogDtos.StockPatch;
import com.kovil.catalog.api.CatalogDtos.VariantStock;
import com.kovil.catalog.api.ProductApproved;
import com.kovil.catalog.api.ProductCheckInput;
import com.kovil.catalog.api.ProductPriceChanged;
import com.kovil.inventory.api.InventoryApi;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerWithdrawalApi;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.CursorPage;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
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
  private final InventoryApi inventory;
  private final ProductAutoApproval autoApproval;
  private final ProductTranslationService translations;
  private final SellerWithdrawalApi withdrawals;

  ProductSellerService(
      ProductRepository products,
      CatalogQueryRepository queries,
      ProductViews views,
      SellerApi sellers,
      ApplicationEventPublisher events,
      ProductCategorizer categorizer,
      InventoryApi inventory,
      ProductAutoApproval autoApproval,
      ProductTranslationService translations,
      SellerWithdrawalApi withdrawals) {
    this.products = products;
    this.queries = queries;
    this.views = views;
    this.sellers = sellers;
    this.events = events;
    this.categorizer = categorizer;
    this.inventory = inventory;
    this.autoApproval = autoApproval;
    this.translations = translations;
    this.withdrawals = withdrawals;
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
    if (draft.shipping() != null) {
      products.updateShipping(id, draft.shipping());
    }
    translations.translateSaved(publicId);
    return views.sellerProduct(reload(publicId));
  }

  /** {@code status} is a ProductStatus name, or null for every status. */
  @Transactional(readOnly = true)
  public CursorPage<SellerProduct> list(long sellerUserId, String status, String cursor, int size) {
    CatalogCursor after = CatalogCursor.decode(cursor);
    long afterId = after == null ? 0L : after.id();
    List<ProductRow> rows =
        products.pageBySeller(sellerUserId, parseStatus(status), afterId, size + 1);
    CursorPage<ProductRow> page =
        CursorPage.of(rows, size, r -> new CatalogCursor("", r.id()).position());
    return new CursorPage<>(
        page.items().stream().map(views::sellerProduct).toList(), page.nextCursor());
  }

  /** Product count per status name for the seller's list tabs. */
  @Transactional(readOnly = true)
  public Map<String, Long> statusCounts(long sellerUserId) {
    return products.countBySellerStatus(sellerUserId).entrySet().stream()
        .collect(Collectors.toMap(e -> e.getKey().name(), Map.Entry::getValue));
  }

  private static ProductStatus parseStatus(String status) {
    if (status == null) return null;
    try {
      return ProductStatus.valueOf(status);
    } catch (IllegalArgumentException e) {
      throw CatalogErrors.invalid("unknown product status: " + status);
    }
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
    products.updateFields(row.id(), merge(row, patch), patchedCategory(row, patch));
    publishPriceChange(row, patch);
    if (patch.shipping() != null) {
      products.updateShipping(row.id(), patch.shipping());
    }
    if (patch.variants() != null) {
      products.replaceVariants(row.id(), patch.variants());
    }
    if (patch.sizeChart() != null) {
      products.replaceSizeChart(row.id(), patch.sizeChart());
    }
    if (patch.color() != null) {
      products.updateColor(row.id(), colorCode(patch.color()), colorName(patch.color()));
    }
    if (patch.images() != null) {
      products.replaceImages(row.id(), patch.images());
    }
    translations.translateSaved(publicId);
    return views.sellerProduct(reload(publicId));
  }

  /** A draft may move to another category; unknown ids are rejected like on create. */
  private long patchedCategory(ProductRow row, ProductPatch patch) {
    if (patch.categoryId() == null) {
      return row.categoryId();
    }
    return queries
        .categoryIdByPublicId(patch.categoryId())
        .orElseThrow(() -> CatalogErrors.invalid("categoryId"));
  }

  /** Price-only edit that works on LIVE and PAUSED products too. */
  @Transactional
  public SellerProduct updatePrice(long sellerUserId, UUID publicId, PricePatch patch) {
    ProductRow row = stockPriceOwned(sellerUserId, publicId);
    if (patch == null) {
      throw CatalogErrors.invalid("body required");
    }
    if (products.isPriceLocked(row.id())) {
      throw CatalogErrors.conflict("PRICE_LOCKED", "Price is locked by an open period discount");
    }
    ProductPatch asPatch =
        new ProductPatch(
            null, null, patch.priceKrw(), patch.compareAtKrw(), null, null, null, null, null, null);
    ProductDraftValidator.validatePatch(asPatch, row.priceKrw(), row.compareAtKrw());
    products.updateFields(row.id(), merge(row, asPatch), row.categoryId());
    publishPriceChange(row, asPatch);
    return views.sellerProduct(reload(publicId));
  }

  /** Sets per-option stock on the catalog row and the inventory ledger in one transaction. */
  @Transactional
  public SellerProduct updateStock(long sellerUserId, UUID publicId, StockPatch patch) {
    ProductRow row = stockPriceOwned(sellerUserId, publicId);
    ProductDraftValidator.validateStockPatch(patch);
    for (VariantStock v : patch.variants()) {
      long variantId =
          products
              .variantId(row.id(), v.id())
              .orElseThrow(() -> CatalogErrors.invalid("variant.id"));
      products.setVariantStock(variantId, v.stock());
      inventory.setOnHand(variantId, v.stock());
    }
    return views.sellerProduct(reload(publicId));
  }

  /** Stop sale hides the product from buyers (only LIVE is purchasable); stock stays editable. */
  @Transactional
  public SellerProduct stopSale(long sellerUserId, UUID publicId) {
    return moveStatus(sellerUserId, publicId, ProductStatus.PAUSED);
  }

  @Transactional
  public SellerProduct resumeSale(long sellerUserId, UUID publicId) {
    requireNotWithdrawing(sellerUserId);
    return moveStatus(sellerUserId, publicId, ProductStatus.LIVE);
  }

  private SellerProduct moveStatus(long sellerUserId, UUID publicId, ProductStatus to) {
    ProductRow row = owned(publicId, sellerUserId);
    products.setStatus(row.id(), row.status().moveTo(to), null, null);
    return views.sellerProduct(reload(publicId));
  }

  private ProductRow stockPriceOwned(long sellerUserId, UUID publicId) {
    ProductRow row = owned(publicId, sellerUserId);
    if (!row.status().isStockPriceEditable()) {
      throw CatalogErrors.illegalTransition(row.status().name(), "EDIT");
    }
    return row;
  }

  private void publishPriceChange(ProductRow row, ProductPatch patch) {
    if (patch.priceKrw() != null && patch.priceKrw() != row.priceKrw()) {
      Long compareAt = patch.compareAtKrw() != null ? patch.compareAtKrw() : row.compareAtKrw();
      events.publishEvent(
          new ProductPriceChanged(row.publicId(), row.priceKrw(), patch.priceKrw(), compareAt));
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
    requireNotWithdrawing(sellerUserId);
    ProductRow row = owned(publicId, sellerUserId);
    ProductStatus next = row.status().moveTo(ProductStatus.PENDING_REVIEW);
    List<String> violations =
        autoApproval.violations(
            new ProductCheckInput(
                row.title(), row.description(), row.brand(), row.id(), row.categoryId()));
    if (!violations.isEmpty()) {
      throw CatalogErrors.autoCheckFailed(String.join(",", violations));
    }
    products.setStatus(row.id(), next.moveTo(ProductStatus.LIVE), null, null);
    events.publishEvent(new ProductApproved(publicId, sellerUserId));
    categorizer.suggest(row.id(), row.title(), row.description());
    return views.sellerProduct(reload(publicId));
  }

  /** A seller who filed to leave keeps every product hidden (S-35). */
  private void requireNotWithdrawing(long sellerUserId) {
    if (withdrawals.hasFiledWithdrawal(sellerUserId)) {
      throw CatalogErrors.withdrawalFiled();
    }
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
        p.brand() != null ? p.brand() : row.brand(),
        p.fit() != null ? p.fit() : row.fit(),
        row.originCountry(),
        p.priceKrw() != null ? p.priceKrw() : row.priceKrw(),
        p.compareAtKrw() != null ? p.compareAtKrw() : row.compareAtKrw());
  }

  /** A cleared choice (no code) stores NULL; a linked choice keeps its standard code. */
  private static String colorCode(ColorChoice c) {
    return c.code();
  }

  private static String colorName(ColorChoice c) {
    return c.name() == null || c.name().isBlank() ? null : c.name().trim();
  }

  private static <T> List<T> orEmpty(List<T> values) {
    return values == null ? List.of() : values;
  }

  private static String orEmpty(String value) {
    return value == null ? "" : value;
  }
}
