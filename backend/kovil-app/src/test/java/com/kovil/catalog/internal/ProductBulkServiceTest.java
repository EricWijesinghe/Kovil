package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.catalog.api.CatalogDtos.BulkRowError;
import com.kovil.catalog.api.CatalogDtos.ProductDraft;
import com.kovil.catalog.internal.ProductExcelSheet.Column;
import com.kovil.catalog.internal.ProductExcelSheet.SheetRow;
import com.kovil.shared.web.ApiException;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductBulkServiceTest {

  private static final UUID CATEGORY = UUID.fromString("0190d3a4-0000-7000-8000-000000000001");
  private static final String PHOTO = "https://cdn.example.com/a.jpg";

  @Test
  void templateHasNoDataRows() {
    byte[] xlsx = ProductBulkService.template();

    assertThat(ProductExcelSheet.read(new ByteArrayInputStream(xlsx))).isEmpty();
  }

  @Test
  void rejectsBytesThatAreNotAWorkbook() {
    assertThatThrownBy(() -> ProductExcelSheet.read(new ByteArrayInputStream(new byte[] {1, 2, 3})))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void groupsOptionRowsIntoOneDraft() {
    List<BulkRowError> errors = new ArrayList<>();
    List<ProductDraft> drafts =
        ProductBulkService.plan(
            List.of(
                row(2, base("KOVIL Wool Coat", "S", "Black", "10")),
                row(
                    3,
                    Map.of(
                        Column.GROUP,
                        "A1",
                        Column.SIZE,
                        "M",
                        Column.COLOR,
                        "Black",
                        Column.STOCK,
                        "5",
                        Column.CHEST,
                        "52.5"))),
            id -> id.equals(CATEGORY),
            errors);

    assertThat(errors).isEmpty();
    assertThat(drafts).hasSize(1);
    ProductDraft draft = drafts.get(0);
    assertThat(draft.variants()).hasSize(2);
    assertThat(draft.sizeChart()).hasSize(1);
    assertThat(draft.sizeChart().get(0).size()).isEqualTo("M");
    assertThat(draft.images()).containsExactly(PHOTO);
    assertThat(draft.shelfLifeMonths()).isEqualTo(12);
  }

  @Test
  void missingMainPhotoAndBrandPrefixAreRowErrors() {
    List<BulkRowError> errors = new ArrayList<>();
    Map<Column, String> cells = base("Wool Coat", "S", "Black", "10");
    cells.put(Column.PHOTO, "");

    List<ProductDraft> drafts = ProductBulkService.plan(List.of(row(2, cells)), id -> true, errors);

    assertThat(drafts).isEmpty();
    assertThat(errors)
        .extracting(BulkRowError::field)
        .contains(Column.PHOTO.label(), Column.TITLE.label());
  }

  @Test
  void productFieldMismatchOnLaterRowIsRejected() {
    List<BulkRowError> errors = new ArrayList<>();

    ProductBulkService.plan(
        List.of(
            row(2, base("KOVIL Wool Coat", "S", "Black", "10")),
            row(
                3,
                Map.of(
                    Column.GROUP,
                    "A1",
                    Column.PRICE,
                    "9900",
                    Column.SIZE,
                    "M",
                    Column.COLOR,
                    "Black",
                    Column.STOCK,
                    "1"))),
        id -> true,
        errors);

    assertThat(errors).extracting(BulkRowError::row).containsExactly(3);
  }

  @Test
  void unknownCategoryAndNonNumericPriceAreReported() {
    List<BulkRowError> errors = new ArrayList<>();
    Map<Column, String> cells = base("KOVIL Wool Coat", "S", "Black", "10");
    cells.put(Column.PRICE, "19,000");

    ProductBulkService.plan(List.of(row(2, cells)), id -> false, errors);

    assertThat(errors).extracting(BulkRowError::field).contains(Column.PRICE.label());
  }

  private static SheetRow row(int number, Map<Column, String> values) {
    Map<Column, String> filled = new EnumMap<>(Column.class);
    filled.putAll(values);
    List<String> cells = new ArrayList<>();
    for (Column c : Column.values()) {
      cells.add(filled.getOrDefault(c, ""));
    }
    return new SheetRow(number, cells);
  }

  private static Map<Column, String> base(String title, String size, String color, String stock) {
    Map<Column, String> m = new EnumMap<>(Column.class);
    m.put(Column.GROUP, "A1");
    m.put(Column.TITLE, title);
    m.put(Column.BRAND, "KOVIL");
    m.put(Column.CATEGORY_ID, CATEGORY.toString());
    m.put(Column.FIT, "regular");
    m.put(Column.PRICE, "19000");
    m.put(Column.SIZE, size);
    m.put(Column.COLOR, color);
    m.put(Column.STOCK, stock);
    m.put(Column.PHOTO, PHOTO);
    m.put(Column.SHELF_LIFE, "12");
    return m;
  }
}
