package com.kovil.catalog.internal;

import com.kovil.shared.web.ApiException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Bulk product sheet: the template written for sellers and the reader for their upload. Columns are
 * read by position, so the header labels are for humans and may change without breaking uploads.
 */
final class ProductExcelSheet {

  static final int MAX_ROWS = 2_000;
  private static final String SHEET = "products";
  private static final String GUIDE_SHEET = "guide";
  private static final String[] GUIDE = {
    "One row per option (size + color). Rows with the same Product key form one product.",
    "Product-level columns (title, brand, category, fit, price, photos, cosmetics) are read on the first row of each product key.",
    "Required: Product key, Title, Brand, Category ID, Fit, Price KRW, Option size, Option color, Stock, Main photo URL (first row).",
    "Measurements (chest, waist, length) are optional. Put the size's measurement on any row with that size.",
    "Title: 5-100 characters, starts with the brand name, then the product name. Example: KOVIL Wool Blend Long Coat",
    "Title: no hashtags (#) and no emoji. Example rejected: #SALE KOVIL coat!!",
    "Photos: https URLs. Extra photo URLs may be separated by spaces or semicolons.",
    "Cosmetics only: Min remaining shelf life (months) and Responsible seller (the Korean term is 책임판매업자)."
  };

  /** Column order is the upload contract. */
  enum Column {
    GROUP("Product key"),
    TITLE("Title"),
    BRAND("Brand"),
    CATEGORY_ID("Category ID"),
    FIT("Fit"),
    ORIGIN("Origin country"),
    DESCRIPTION("Description"),
    PRICE("Price KRW"),
    COMPARE_AT("Compare-at KRW"),
    SIZE("Option size"),
    COLOR("Option color"),
    STOCK("Stock"),
    CHEST("Chest cm"),
    WAIST("Waist cm"),
    LENGTH("Length cm"),
    PHOTO("Main photo URL"),
    EXTRA_PHOTOS("Extra photo URLs"),
    SHELF_LIFE("Min remaining shelf life (months)"),
    RESPONSIBLE_SELLER("Responsible seller");

    private final String label;

    Column(String label) {
      this.label = label;
    }

    String label() {
      return label;
    }
  }

  /** One data row; {@code number} is the 1-based spreadsheet row shown to the seller. */
  record SheetRow(int number, List<String> cells) {
    String cell(Column column) {
      return column.ordinal() < cells.size() ? cells.get(column.ordinal()).trim() : "";
    }
  }

  private ProductExcelSheet() {}

  static byte[] template() {
    try (Workbook wb = new XSSFWorkbook();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Sheet sheet = wb.createSheet(SHEET);
      var header = sheet.createRow(0);
      for (Column c : Column.values()) {
        header.createCell(c.ordinal()).setCellValue(c.label());
        sheet.setColumnWidth(c.ordinal(), 22 * 256);
      }
      Sheet guide = wb.createSheet(GUIDE_SHEET);
      for (int i = 0; i < GUIDE.length; i++) {
        guide.createRow(i).createCell(0).setCellValue(GUIDE[i]);
      }
      wb.write(out);
      return out.toByteArray();
    } catch (IOException e) {
      throw new IllegalStateException("template generation failed", e);
    }
  }

  /**
   * Reads the first sheet; blank rows are skipped. Throws VALIDATION_FAILED if not an .xlsx file.
   */
  static List<SheetRow> read(InputStream in) {
    try (Workbook wb = new XSSFWorkbook(in)) {
      Sheet sheet = wb.getSheetAt(0);
      DataFormatter fmt = new DataFormatter();
      List<SheetRow> rows = new ArrayList<>();
      for (Row row : sheet) {
        if (row.getRowNum() == 0) {
          continue;
        }
        List<String> cells = new ArrayList<>();
        for (Column c : Column.values()) {
          cells.add(fmt.formatCellValue(row.getCell(c.ordinal())).trim());
        }
        if (cells.stream().allMatch(String::isEmpty)) {
          continue;
        }
        if (rows.size() == MAX_ROWS) {
          throw CatalogErrors.invalid("too many rows (max " + MAX_ROWS + ")");
        }
        rows.add(new SheetRow(row.getRowNum() + 1, cells));
      }
      return rows;
    } catch (IOException | RuntimeException e) {
      if (e instanceof ApiException api) {
        throw api;
      }
      throw CatalogErrors.invalid("file is not a valid .xlsx workbook");
    }
  }
}
