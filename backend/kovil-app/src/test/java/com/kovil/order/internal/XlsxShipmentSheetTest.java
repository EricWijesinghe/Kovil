package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.order.internal.XlsxShipmentSheet.Row;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

class XlsxShipmentSheetTest {

  private static final String HEADER =
      "<row r=\"1\"><c r=\"A1\" t=\"inlineStr\"><is><t>주문번호</t></is></c>"
          + "<c r=\"B1\" t=\"inlineStr\"><is><t>택배사</t></is></c>"
          + "<c r=\"C1\" t=\"inlineStr\"><is><t>송장번호</t></is></c></row>";

  @Test
  void readsDataRowsAndSkipsBlankRows() {
    String sheet =
        "<worksheet><sheetData>"
            + HEADER
            + "<row r=\"2\"><c r=\"A2\" t=\"inlineStr\"><is><t>20261208-0001</t></is></c>"
            + "<c r=\"B2\" t=\"inlineStr\"><is><t>CJ_LOGISTICS</t></is></c>"
            + "<c r=\"C2\"><v>689312045521</v></c></row>"
            + "<row r=\"3\"/>"
            + "</sheetData></worksheet>";

    List<Row> rows = XlsxShipmentSheet.read(workbook(sheet, null));

    assertThat(rows).containsExactly(new Row(2, "20261208-0001", "CJ_LOGISTICS", "689312045521"));
  }

  @Test
  void resolvesSharedStringCells() {
    String shared =
        "<sst><si><t>20261208-0014</t></si><si><t>HANJIN</t></si><si><t>5120033</t></si></sst>";
    String sheet =
        "<worksheet><sheetData>"
            + HEADER
            + "<row r=\"2\"><c r=\"A2\" t=\"s\"><v>0</v></c>"
            + "<c r=\"B2\" t=\"s\"><v>1</v></c>"
            + "<c r=\"C2\" t=\"s\"><v>2</v></c></row>"
            + "</sheetData></worksheet>";

    List<Row> rows = XlsxShipmentSheet.read(workbook(sheet, shared));

    assertThat(rows).containsExactly(new Row(2, "20261208-0014", "HANJIN", "5120033"));
  }

  @Test
  void keepsRowWithMissingTrackingAsEmptyField() {
    String sheet =
        "<worksheet><sheetData>"
            + HEADER
            + "<row r=\"2\"><c r=\"A2\" t=\"inlineStr\"><is><t>20261208-0020</t></is></c>"
            + "<c r=\"B2\" t=\"inlineStr\"><is><t>HANJIN</t></is></c></row>"
            + "</sheetData></worksheet>";

    List<Row> rows = XlsxShipmentSheet.read(workbook(sheet, null));

    assertThat(rows).containsExactly(new Row(2, "20261208-0020", "HANJIN", ""));
  }

  @Test
  void rejectsSheetWithoutTrackingColumn() {
    String header =
        "<row r=\"1\"><c r=\"A1\" t=\"inlineStr\"><is><t>주문번호</t></is></c>"
            + "<c r=\"B1\" t=\"inlineStr\"><is><t>택배사</t></is></c></row>";
    String sheet = "<worksheet><sheetData>" + header + "</sheetData></worksheet>";

    assertThatThrownBy(() -> XlsxShipmentSheet.read(workbook(sheet, null)))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.IMPORT_INVALID);
  }

  @Test
  void rejectsFileThatIsNotAZipArchive() {
    assertThatThrownBy(
            () -> XlsxShipmentSheet.read("not a workbook".getBytes(StandardCharsets.UTF_8)))
        .isInstanceOf(ApiException.class)
        .extracting("code")
        .isEqualTo(ErrorCode.IMPORT_INVALID);
  }

  private static byte[] workbook(String sheet, String sharedStrings) {
    try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(bytes)) {
      put(zip, "xl/worksheets/sheet1.xml", sheet);
      if (sharedStrings != null) {
        put(zip, "xl/sharedStrings.xml", sharedStrings);
      }
      zip.close();
      return bytes.toByteArray();
    } catch (java.io.IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static void put(ZipOutputStream zip, String name, String body)
      throws java.io.IOException {
    zip.putNextEntry(new ZipEntry(name));
    zip.write(body.getBytes(StandardCharsets.UTF_8));
    zip.closeEntry();
  }
}
