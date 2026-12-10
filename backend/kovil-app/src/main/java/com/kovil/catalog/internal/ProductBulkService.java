package com.kovil.catalog.internal;

import com.kovil.catalog.api.CatalogDtos.BulkRowError;
import com.kovil.catalog.api.CatalogDtos.BulkUploadResult;
import com.kovil.catalog.api.CatalogDtos.ProductDraft;
import com.kovil.catalog.api.CatalogDtos.SizeRow;
import com.kovil.catalog.api.CatalogDtos.VariantDraft;
import com.kovil.catalog.internal.ProductExcelSheet.Column;
import com.kovil.catalog.internal.ProductExcelSheet.SheetRow;
import com.kovil.seller.api.SellerApi;
import com.kovil.shared.web.ApiException;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Excel bulk registration. Validates the whole sheet first; creates DRAFT products only when every
 * row passes, so a failed upload leaves nothing behind.
 */
@Service
public class ProductBulkService {

  private static final Pattern PHOTO_SEPARATOR = Pattern.compile("[\\s;]+");
  private static final Pattern WHOLE_NUMBER = Pattern.compile("\\d{1,9}");

  private final ProductSellerService sellerProducts;
  private final CatalogQueryRepository queries;
  private final SellerApi sellers;

  ProductBulkService(
      ProductSellerService sellerProducts, CatalogQueryRepository queries, SellerApi sellers) {
    this.sellerProducts = sellerProducts;
    this.queries = queries;
    this.sellers = sellers;
  }

  public static byte[] template() {
    return ProductExcelSheet.template();
  }

  @Transactional
  public BulkUploadResult upload(long sellerUserId, byte[] xlsx) {
    if (!sellers.isApprovedSeller(sellerUserId)) {
      throw CatalogErrors.forbidden();
    }
    List<SheetRow> rows = ProductExcelSheet.read(new ByteArrayInputStream(xlsx));
    List<BulkRowError> errors = new ArrayList<>();
    List<ProductDraft> drafts =
        plan(rows, id -> queries.categoryIdByPublicId(id).isPresent(), errors);
    if (!errors.isEmpty()) {
      return new BulkUploadResult(List.of(), errors);
    }
    List<UUID> created = new ArrayList<>();
    for (ProductDraft draft : drafts) {
      created.add(sellerProducts.create(sellerUserId, draft).id());
    }
    return new BulkUploadResult(created, List.of());
  }

  /** Groups rows by product key into drafts; every problem is appended to {@code errors}. */
  static List<ProductDraft> plan(
      List<SheetRow> rows, Predicate<UUID> categoryExists, List<BulkRowError> errors) {
    Map<String, List<SheetRow>> groups = new LinkedHashMap<>();
    for (SheetRow row : rows) {
      String key = row.cell(Column.GROUP);
      if (key.isEmpty()) {
        errors.add(new BulkRowError(row.number(), Column.GROUP.label(), "required"));
      } else {
        groups.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
      }
    }
    List<ProductDraft> drafts = new ArrayList<>();
    for (List<SheetRow> group : groups.values()) {
      ProductDraft draft = draftOf(group, categoryExists, errors);
      if (draft != null) {
        drafts.add(draft);
      }
    }
    return drafts;
  }

  private static ProductDraft draftOf(
      List<SheetRow> group, Predicate<UUID> categoryExists, List<BulkRowError> errors) {
    int before = errors.size();
    SheetRow first = group.get(0);
    checkSameProductFields(group, errors);
    String title = first.cell(Column.TITLE);
    String brand = first.cell(Column.BRAND);
    requireText(first, Column.TITLE, errors);
    requireText(first, Column.BRAND, errors);
    UUID categoryId = uuid(first, Column.CATEGORY_ID, errors);
    if (categoryId != null && !categoryExists.test(categoryId)) {
      errors.add(new BulkRowError(first.number(), Column.CATEGORY_ID.label(), "unknown category"));
    }
    requireText(first, Column.FIT, errors);
    Long price = wholeNumber(first, Column.PRICE, errors);
    Long compareAt = optionalWholeNumber(first, Column.COMPARE_AT, errors);
    List<String> photos = photos(first);
    if (photos.isEmpty()) {
      errors.add(new BulkRowError(first.number(), Column.PHOTO.label(), "required"));
    }
    Optional<String> titleViolation = ProductTitleRule.check(title, brand);
    if (titleViolation.isPresent()) {
      errors.add(new BulkRowError(first.number(), Column.TITLE.label(), titleViolation.get()));
    }
    List<VariantDraft> variants = new ArrayList<>();
    Map<String, SizeRow> chart = new LinkedHashMap<>();
    for (SheetRow row : group) {
      variants.add(variantOf(row, errors));
      sizeRowOf(row, chart, errors);
    }
    if (errors.size() > before) {
      return null;
    }
    ProductDraft draft =
        new ProductDraft(
            title,
            first.cell(Column.DESCRIPTION),
            brand,
            categoryId,
            price,
            compareAt,
            first.cell(Column.FIT),
            blankToNull(first.cell(Column.ORIGIN)),
            variants,
            List.copyOf(chart.values()),
            photos,
            optionalWholeInt(first, Column.SHELF_LIFE, errors),
            blankToNull(first.cell(Column.RESPONSIBLE_SELLER)));
    return checkDraft(first, draft, errors);
  }

  /**
   * Runs the same draft rules the single-product API uses; reports the failure on the first row.
   */
  private static ProductDraft checkDraft(
      SheetRow first, ProductDraft draft, List<BulkRowError> errors) {
    try {
      ProductDraftValidator.validateDraft(draft);
      return draft;
    } catch (ApiException e) {
      errors.add(new BulkRowError(first.number(), "product", e.getMessage()));
      return null;
    }
  }

  private static void checkSameProductFields(List<SheetRow> group, List<BulkRowError> errors) {
    SheetRow first = group.get(0);
    for (SheetRow row : group.subList(1, group.size())) {
      for (Column c : Column.values()) {
        if (isProductLevel(c) && !row.cell(c).isEmpty() && !row.cell(c).equals(first.cell(c))) {
          errors.add(
              new BulkRowError(
                  row.number(), c.label(), "must match the first row of this product"));
        }
      }
    }
  }

  private static boolean isProductLevel(Column c) {
    return switch (c) {
      case SIZE, COLOR, STOCK, CHEST, WAIST, LENGTH, GROUP -> false;
      default -> true;
    };
  }

  private static VariantDraft variantOf(SheetRow row, List<BulkRowError> errors) {
    requireText(row, Column.SIZE, errors);
    requireText(row, Column.COLOR, errors);
    Long stock = wholeNumber(row, Column.STOCK, errors);
    return new VariantDraft(
        row.cell(Column.SIZE),
        row.cell(Column.COLOR),
        stock == null ? 0 : (int) Math.min(stock, Integer.MAX_VALUE));
  }

  /**
   * One size-chart row per size; rows of the same size may repeat the measurement but not change
   * it.
   */
  private static void sizeRowOf(
      SheetRow row, Map<String, SizeRow> chart, List<BulkRowError> errors) {
    BigDecimal chest = decimal(row, Column.CHEST, errors);
    BigDecimal waist = decimal(row, Column.WAIST, errors);
    BigDecimal length = decimal(row, Column.LENGTH, errors);
    String size = row.cell(Column.SIZE);
    if ((chest == null && waist == null && length == null) || size.isEmpty()) {
      return;
    }
    SizeRow next = new SizeRow(size, chest, waist, length);
    SizeRow existing = chart.putIfAbsent(size, next);
    if (existing != null && !existing.equals(next)) {
      errors.add(
          new BulkRowError(
              row.number(), Column.CHEST.label(), "measurements differ for size " + size));
    }
  }

  private static void requireText(SheetRow row, Column c, List<BulkRowError> errors) {
    if (row.cell(c).isEmpty()) {
      errors.add(new BulkRowError(row.number(), c.label(), "required"));
    }
  }

  private static UUID uuid(SheetRow row, Column c, List<BulkRowError> errors) {
    try {
      return UUID.fromString(row.cell(c));
    } catch (IllegalArgumentException e) {
      errors.add(new BulkRowError(row.number(), c.label(), "must be a category ID"));
      return null;
    }
  }

  private static Long wholeNumber(SheetRow row, Column c, List<BulkRowError> errors) {
    String v = row.cell(c);
    if (v.isEmpty()) {
      errors.add(new BulkRowError(row.number(), c.label(), "required"));
      return null;
    }
    return parseWhole(row, c, v, errors);
  }

  private static Long optionalWholeNumber(SheetRow row, Column c, List<BulkRowError> errors) {
    String v = row.cell(c);
    return v.isEmpty() ? null : parseWhole(row, c, v, errors);
  }

  private static Integer optionalWholeInt(SheetRow row, Column c, List<BulkRowError> errors) {
    Long v = optionalWholeNumber(row, c, errors);
    return v == null ? null : (int) Math.min(v, Integer.MAX_VALUE);
  }

  private static Long parseWhole(SheetRow row, Column c, String v, List<BulkRowError> errors) {
    if (!WHOLE_NUMBER.matcher(v).matches()) {
      errors.add(new BulkRowError(row.number(), c.label(), "must be a whole number"));
      return null;
    }
    return Long.parseLong(v);
  }

  private static BigDecimal decimal(SheetRow row, Column c, List<BulkRowError> errors) {
    String v = row.cell(c);
    if (v.isEmpty()) {
      return null;
    }
    try {
      return new BigDecimal(v);
    } catch (NumberFormatException e) {
      errors.add(new BulkRowError(row.number(), c.label(), "must be a number"));
      return null;
    }
  }

  private static List<String> photos(SheetRow first) {
    List<String> urls = new ArrayList<>();
    String main = first.cell(Column.PHOTO);
    if (!main.isEmpty()) {
      urls.add(main);
    }
    for (String extra : PHOTO_SEPARATOR.split(first.cell(Column.EXTRA_PHOTOS))) {
      if (!extra.isEmpty()) {
        urls.add(extra);
      }
    }
    return urls;
  }

  private static String blankToNull(String v) {
    return v.isEmpty() ? null : v;
  }
}
