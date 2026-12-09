package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.address.api.CourierAddressPort.CourierAddress;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShippingLabelCsvTest {

  @Test
  void rendersBomHeaderAndOneQuotedRowPerLabel() {
    var label = new CourierAddress("홍길동", "010-1111-2222", "06236", "서울 강남구 테헤란로 1", "101동 202호");

    String csv = ShippingLabelCsv.render(List.of(label));

    assertThat(csv).startsWith(ShippingLabelCsv.BOM + ShippingLabelCsv.HEADER + "\r\n");
    assertThat(csv)
        .endsWith("\"홍길동\",\"010-1111-2222\",\"06236\",\"서울 강남구 테헤란로 1\",\"101동 202호\",\"\"\r\n");
  }

  @Test
  void escapesQuotesAndGuardsFormulas() {
    assertThat(ShippingLabelCsv.cell("a,\"b\"")).isEqualTo("\"a,\"\"b\"\"\"");
    assertThat(ShippingLabelCsv.cell("=HYPERLINK(\"x\")")).isEqualTo("\"'=HYPERLINK(\"\"x\"\")\"");
    assertThat(ShippingLabelCsv.cell(null)).isEqualTo("\"\"");
  }
}
