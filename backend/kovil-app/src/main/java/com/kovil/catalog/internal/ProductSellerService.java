package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.ColorOption;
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
  private final InventoryApi inventory;
  private final ProductAutoApproval autoApproval;
  private final ProductTranslationService translations;

  ProductSellerService(
      ProductRepository products,
      CatalogQueryRepository queries,
      ProductViews views,
      SellerApi sellers,
      ApplicationEventPublisher events,
      ProductCategorizer categorizer,
      InventoryApi inventory,
      ProductAutoApproval autoApproval,
      ProductTranslationService translations) {
    this.products = products;
    this.queries = queries;
    this.views = views;
    this.sellers = sellers;
    this.events = events;
    this.categorizer = categorizer;
    this.inventory = inventory;
    this.autoApproval = autoApproval;
    this.translations = translations;
  }

  public List<ColorOption> colorStandards() {
    return ColorStandard.options();
  }

  @Transactional(readOnly = true)
  public ProductTranslationService.TextView translationText(long sellerUserId, UUID publicId) {
    return translations.textView(owned(publicId, sellerUserId).id());
  }

  @Transactional
  public ProductTranslationService.TextView editTitle(
      long sellerUserId, UUID publicId, String lang, String title) {
    long id = owned(publicId, sellerUserId).id();
    translations.editTitle(id, lang, title);
    return translations.textView(id);
  }

  @Transactional(readOnly = true)
  public List<ProductTranslationService.ImageTranslation> imageTranslations(
      long sellerUserId, UUID publicId) {
    return translations.imageTranslations(owned(publicId, sellerUserId).id(), "en");
  }

  @Transactional
  public ProductTranslationService.ImageTranslation retranslateImage(
      long sellerUserId, UUID publicId, int position) {
    return translations.retranslateImage(owned(publicId, sellerUserId).id(), position);
  }

  @Transactional
  public void skipImage(long sellerUserId, UUID publicId, int position) {
    translations.skipImage(owned(publicId, sellerUserId).id(), position);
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

  /** Price-only edit that works on LIVE and PAUSED products too. */
  @Transactional
  public SellerProduct updatePrice(long sellerUserId, UUID publicId, PricePatch patch) {
    ProductRow row = stockPriceOwned(sellerUserId, publicId);
    if (patch == null) {
      throw CatalogErrors.invalid("body required");
    }
    ProductPatch asPatch =
        new ProductPatch(null, null, patch.priceKrw(), patch.compareAtKrw(), null);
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
    boolean autoApproved =
        autoApproval
            .firstViolation(new ProductCheckInput(row.title(), row.description(), row.brand()))
            .isEmpty();
    products.setStatus(row.id(), autoApproved ? next.moveTo(ProductStatus.LIVE) : next, null, null);
    if (autoApproved) {
      events.publishEvent(new ProductApproved(publicId, sellerUserId));
    }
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
