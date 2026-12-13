package com.kovil.catalog.internal;

import static java.util.stream.Collectors.groupingBy;

import com.kovil.catalog.api.CatalogDtos.Category;
import com.kovil.catalog.api.CatalogDtos.CategoryList;
import com.kovil.catalog.api.CatalogDtos.ListRequest;
import com.kovil.catalog.api.CatalogDtos.ProductDetail;
import com.kovil.catalog.api.CatalogDtos.ProductListPage;
import com.kovil.catalog.api.CatalogDtos.ProductSummary;
import com.kovil.catalog.api.CatalogDtos.SizeReference;
import com.kovil.catalog.api.CatalogDtos.SizeRow;
import com.kovil.catalog.api.CatalogDtos.Variant;
import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerIdentityView;
import com.kovil.seller.api.SellerShippingFees;
import com.kovil.seller.api.SellerShippingFees.ShippingQuote;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.ImageResizeUrl;
import com.kovil.shared.web.Limit;
import com.kovil.system.SettingsService;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Public reads: category tree, LIVE listing with filters and search, LIVE product detail. */
@Service
public class CatalogQueryService {

  private static final String DEFAULT_LANG = "ko";
  private static final int MAX_TEXT = 100;
  private static final Set<String> FITS = Set.of("slim", "regular", "relaxed", "oversized");
  private static final int SIMILAR_LIMIT = 8;
  private static final int COVER_WIDTH = 240;

  /** Live title words offered to the typo fix on a first-page miss. */
  private static final int TYPO_VOCABULARY_LIMIT = 5000;

  private final CatalogQueryRepository queries;
  private final ProductRepository products;
  private final ProductFacets facets;
  private final SellerApi sellers;
  private final SellerShippingFees shipping;
  private final SemanticRerank semantic;
  private final SettingsService settings;
  private final CatalogCache cache;

  public CatalogQueryService(
      CatalogQueryRepository queries,
      ProductRepository products,
      ProductFacets facets,
      SellerApi sellers,
      SellerShippingFees shipping,
      SemanticRerank semantic,
      SettingsService settings,
      CatalogCache cache) {
    this.queries = queries;
    this.products = products;
    this.facets = facets;
    this.sellers = sellers;
    this.shipping = shipping;
    this.semantic = semantic;
    this.settings = settings;
    this.cache = cache;
  }

  @Transactional(readOnly = true)
  public CategoryList categories(String lang) {
    String resolved = lang(lang);
    return cache.categories(resolved, () -> buildCategories(resolved));
  }

  private CategoryList buildCategories(String lang) {
    return new CategoryList(tree(queries.allCategories(lang)));
  }

  /**
   * Root categories with nested children. Rows arrive ordered by sort, so siblings keep that order.
   */
  static List<Category> tree(List<CatalogQueryRepository.CategoryRow> rows) {
    Map<Long, List<CatalogQueryRepository.CategoryRow>> byParent =
        rows.stream()
            .filter(r -> r.parentId() != null)
            .collect(groupingBy(CatalogQueryRepository.CategoryRow::parentId));
    return rows.stream().filter(r -> r.parentId() == null).map(r -> node(r, byParent)).toList();
  }

  @Transactional(readOnly = true)
  public ProductListPage list(ListRequest req) {
    Long root = req.categoryId() == null ? null : categoryId(req.categoryId());
    return page(root, req);
  }

  @Transactional(readOnly = true)
  public ProductListPage byCategory(String slug, ListRequest req) {
    long root = queries.categoryIdBySlug(slug).orElseThrow(CatalogErrors::notFound);
    return page(root, req);
  }

  @Transactional(readOnly = true)
  public ProductDetail detail(UUID publicId, String lang) {
    String resolved = lang(lang);
    return cache.productDetail(publicId, resolved, () -> buildDetail(publicId, resolved));
  }

  private ProductDetail buildDetail(UUID publicId, String lang) {
    CatalogQueryRepository.DetailCore core =
        queries.detailCore(publicId, lang).orElseThrow(CatalogErrors::notFound);
    SellerIdentityView seller =
        sellers.identityOf(core.sellerUserId()).orElseThrow(CatalogErrors::notFound);
    List<Variant> variants = products.variants(core.id());
    List<SizeRow> chart = products.sizeChart(core.id());
    List<SizeReference> references =
        SizeConversion.forSizes(core.sizeKind(), variants.stream().map(Variant::size).toList())
            .stream()
            .map(r -> new SizeReference(r.kr(), r.us(), r.eu(), r.uk(), r.jp()))
            .toList();
    // shortcut: the quote is cached with the detail (5 min TTL), so a fee change shows on the
    // product page within that window; checkout always charges the live quote.
    ShippingQuote quote = shipping.quote(core.sellerUserId(), core.priceKrw());
    String locale = lang(lang);
    List<CatalogQueryRepository.ImageView> images = queries.detailImages(core.id(), locale);
    boolean imagesTranslated = images.stream().anyMatch(i -> i.translatedUrl() != null);
    return new ProductDetail(
        publicId,
        core.title(),
        core.brand(),
        core.category(),
        core.priceKrw(),
        core.compareAtKrw(),
        core.fit(),
        core.originCountry(),
        images.stream().map(i -> Objects.requireNonNullElse(i.translatedUrl(), i.url())).toList(),
        variants,
        chart,
        references,
        seller,
        quote.feeKrw(),
        quote.freeShippingMinKrw(),
        CatalogQueryRepository.isNew(core.createdAt()),
        core.best(),
        core.description(),
        core.originalTitle(),
        core.originalDescription(),
        images.stream().map(CatalogQueryRepository.ImageView::url).toList(),
        core.textTranslated() || imagesTranslated,
        core.modelInfo(),
        core.cosmetics(),
        shipping.dispatchDays(core.sellerUserId()));
  }

  private ProductListPage page(Long root, ListRequest req) {
    ProductQuery q = toQuery(root, req, freeShipMin());
    int size = Limit.clamp(req.limit());
    CatalogCursor cursor = CatalogCursor.decode(req.cursor());
    String vector = semantic.vectorFor(q).orElse(null);
    List<CatalogQueryRepository.SummaryRow> rows = queries.listLive(q, cursor, size + 1, vector);
    boolean firstPage = cursor == null;
    boolean wantFacets = req.facets() && firstPage;
    if (rows.isEmpty() && firstPage && q.text() != null && !req.exact()) {
      return noResultRecovery(q, size, wantFacets);
    }
    return toPage(rows, size, q, vector, wantFacets, null, List.of());
  }

  /**
   * First-page miss: retry once with a typo fix, else show popular items in the same category as
   * similar.
   */
  private ProductListPage noResultRecovery(ProductQuery q, int size, boolean wantFacets) {
    String fixed =
        SearchTypoCorrector.correct(q.text(), queries.liveTitleWords(TYPO_VOCABULARY_LIMIT));
    if (fixed != null) {
      ProductQuery retry = q.withText(fixed);
      String vector = semantic.vectorFor(retry).orElse(null);
      List<CatalogQueryRepository.SummaryRow> rows =
          queries.listLive(retry, null, size + 1, vector);
      if (!rows.isEmpty()) {
        return toPage(rows, size, retry, vector, wantFacets, fixed, List.of());
      }
    }
    List<ProductSummary> similar =
        queries.listLive(similarQuery(q), null, SIMILAR_LIMIT, null).stream()
            .map(CatalogQueryRepository::toSummary)
            .toList();
    return toPage(List.of(), size, q, null, wantFacets, null, similar);
  }

  private ProductListPage toPage(
      List<CatalogQueryRepository.SummaryRow> rows,
      int size,
      ProductQuery q,
      String vector,
      boolean wantFacets,
      String didYouMean,
      List<ProductSummary> similar) {
    CursorPage<CatalogQueryRepository.SummaryRow> page =
        CursorPage.of(rows, size, r -> new CatalogCursor(r.sortKey(), r.id()).position());
    return new ProductListPage(
        page.items().stream().map(CatalogQueryRepository::toSummary).toList(),
        page.nextCursor(),
        wantFacets ? facets.of(q, vector) : null,
        didYouMean,
        similar);
  }

  /**
   * Unfiltered popular listing in the query's category subtree (the failed text match is dropped).
   */
  private static ProductQuery similarQuery(ProductQuery q) {
    return new ProductQuery(
        q.categoryId(),
        null,
        null,
        null,
        null,
        null,
        null,
        false,
        q.freeShipMinKrw(),
        ProductSort.POPULAR,
        q.lang());
  }

  private long categoryId(UUID publicId) {
    return queries.categoryIdByPublicId(publicId).orElseThrow(CatalogErrors::notFound);
  }

  /** shipping.free_threshold_krw, resolved per request so an admin change lands without restart. */
  private long freeShipMin() {
    return settings.resolveLong("shipping.free_threshold_krw");
  }

  private static ProductQuery toQuery(Long root, ListRequest req, long freeShipMin) {
    if (req.fit() != null && !FITS.contains(req.fit())) {
      throw CatalogErrors.invalid("fit");
    }
    String text = SearchText.normalize(req.q());
    if (text != null && text.length() > MAX_TEXT) {
      throw CatalogErrors.invalid("q");
    }
    if (req.minPriceKrw() != null
        && req.maxPriceKrw() != null
        && req.minPriceKrw() > req.maxPriceKrw()) {
      throw CatalogErrors.invalid("priceKrw range");
    }
    ProductSort sort = resolveSort(req.sort(), text);
    return new ProductQuery(
        root,
        text,
        req.fit(),
        req.size(),
        blankToNull(req.color()),
        req.minPriceKrw(),
        req.maxPriceKrw(),
        req.freeShipping(),
        freeShipMin,
        sort,
        lang(req.lang()));
  }

  /**
   * Relevance is the default when a text query is present; without text it ranks by sales
   * (Recommended).
   */
  static ProductSort resolveSort(String requested, String text) {
    if (requested == null) {
      return text == null ? ProductSort.NEWEST : ProductSort.RELEVANCE;
    }
    ProductSort sort = ProductSort.parse(requested);
    return sort == ProductSort.RELEVANCE && text == null ? ProductSort.POPULAR : sort;
  }

  private static String blankToNull(String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }

  private static Category node(
      CatalogQueryRepository.CategoryRow r,
      Map<Long, List<CatalogQueryRepository.CategoryRow>> byParent) {
    List<Category> children =
        byParent.getOrDefault(r.id(), List.of()).stream().map(c -> node(c, byParent)).toList();
    return new Category(
        r.publicId(),
        r.slug(),
        r.name(),
        r.icon(),
        r.coverImageKey(),
        coverUrl(r.coverImageKey()),
        children);
  }

  /** Resized photo-circle URL for an absolute or same-zone cover source; null for any other key. */
  static String coverUrl(String key) {
    if (key == null || !(key.startsWith("https://") || key.startsWith("/"))) {
      return null;
    }
    try {
      return ImageResizeUrl.resize(key, COVER_WIDTH);
    } catch (IllegalArgumentException ex) {
      return null;
    }
  }

  private static String lang(String lang) {
    return lang == null || lang.isBlank() ? DEFAULT_LANG : lang;
  }
}
