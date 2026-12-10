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
            TemplateKey.ORDER_SHIPPED, "ja", Map.of("orderNo", "X", "trackingNo", "T1"));

    assertThat(text.body()).isEqualTo("Order X, tracking T1");
  }

  @Test
  void languageTakesPrefixAndDefaultsWhenBlank() {
    assertThat(TemplateCatalog.language("en-US")).isEqualTo("en");
    assertThat(TemplateCatalog.language(" ")).isEqualTo(TemplateCatalog.FALLBACK_LANGUAGE);
    assertThat(TemplateCatalog.language(null)).isEqualTo(TemplateCatalog.FALLBACK_LANGUAGE);
  }

  @Test
  void everyTemplateKeyHasKoreanAndEnglishCopy() {
    for (TemplateKey key : TemplateKey.values()) {
      assertThat(TemplateCatalog.render(key, "ko", Map.of()).title()).as(key + " ko").isNotBlank();
      assertThat(TemplateCatalog.render(key, "en", Map.of()).title()).as(key + " en").isNotBlank();
    }
  }
}
