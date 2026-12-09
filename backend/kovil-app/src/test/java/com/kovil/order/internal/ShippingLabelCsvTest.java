package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.address.api.CourierAddressPort.CourierAddress;
import com.kovil.order.internal.ShippingLabelCsv.Line;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShippingLabelCsvTest {

  private static final CourierAddress LABEL =
      new CourierAddress("홍길동", "010-1111-2222", "06236", "서울 강남구 테헤란로 1", "101동 202호");

  @Test
  void rendersBomHeaderAndOneQuotedRowPerLabel() {
    String csv = ShippingLabelCsv.render(List.of(new Line(LABEL, "")));

    assertThat(csv).startsWith(ShippingLabelCsv.BOM + ShippingLabelCsv.HEADER + "\r\n");
    assertThat(csv)
        .endsWith("\"홍길동\",\"010-1111-2222\",\"06236\",\"서울 강남구 테헤란로 1\",\"101동 202호\",\"\"\r\n");
  }

  @Test
  void writesStoredDeliveryMessageInLastColumn() {
    String csv = ShippingLabelCsv.render(List.of(new Line(LABEL, "문 앞, 공동현관 1234")));

    assertThat(csv).endsWith("\"101동 202호\",\"문 앞, 공동현관 1234\"\r\n");
  }

  @Test
  void escapesQuotesAndGuardsFormulas() {
    assertThat(ShippingLabelCsv.cell("a,\"b\"")).isEqualTo("\"a,\"\"b\"\"\"");
    assertThat(ShippingLabelCsv.cell("=HYPERLINK(\"x\")")).isEqualTo("\"'=HYPERLINK(\"\"x\"\")\"");
    assertThat(ShippingLabelCsv.cell(null)).isEqualTo("\"\"");
  }
}
