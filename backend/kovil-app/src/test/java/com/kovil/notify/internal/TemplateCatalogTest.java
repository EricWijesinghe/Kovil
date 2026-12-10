package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TemplateCatalogTest {

  @Test
  void rendersKoreanForKoLocales() {
    TemplateCatalog.Rendered text =
        TemplateCatalog.render(
            TemplateKey.ORDER_PLACED, "ko-KR", Map.of("orderNo", "KV-20261207-0001"));

    assertThat(text.title()).isEqualTo("주문이 접수되었습니다");
    assertThat(text.body()).isEqualTo("주문번호 KV-20261207-0001");
  }

  @Test
  void unknownLocaleFallsBackToEnglish() {
    TemplateCatalog.Rendered text =
        TemplateCatalog.render(
            TemplateKey.ORDER_SHIPPED,
            "ja",
            Map.of("orderNo", "X", "carrier", "CJ Logistics", "trackingNo", "T1"));

    assertThat(text.body()).isEqualTo("Order X, CJ Logistics tracking T1");
  }

  @Test
  void soldOutAndDelayNoticesHaveKoreanAndEnglishCopy() {
    Map<String, String> vars = Map.of("orderNo", "X");

    assertThat(TemplateCatalog.render(TemplateKey.SOLD_OUT_CANCELLED, "ko", vars).title())
        .contains("품절");
    assertThat(TemplateCatalog.render(TemplateKey.SOLD_OUT_CANCELLED, "en", vars).title())
        .contains("Sold out");
    assertThat(TemplateCatalog.render(TemplateKey.SHIPPING_DELAYED, "en", vars).body())
        .contains("Order X");
  }

  @Test
  void languageTakesPrefixAndDefaultsWhenBlank() {
    assertThat(TemplateCatalog.language("en-US")).isEqualTo("en");
    assertThat(TemplateCatalog.language(" ")).isEqualTo(TemplateCatalog.FALLBACK_LANGUAGE);
    assertThat(TemplateCatalog.language(null)).isEqualTo(TemplateCatalog.FALLBACK_LANGUAGE);
  }
}
