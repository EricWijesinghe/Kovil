package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AlimtalkTemplatesTest {

  private final AlimtalkTemplates templates =
      new AlimtalkTemplates(Map.of("ko", Map.of(TemplateKey.ORDER_SHIPPED, "KA01TP-ko-shipped")));

  @Test
  void resolvesCodePerLanguage() {
    assertThat(templates.code(TemplateKey.ORDER_SHIPPED, "ko-KR")).contains("KA01TP-ko-shipped");
  }

  @Test
  void missingCodeMeansNotApprovedSoChainFallsBack() {
    assertThat(templates.code(TemplateKey.ORDER_SHIPPED, "en-US")).isEmpty();
    assertThat(templates.code(TemplateKey.ORDER_PLACED, "ko")).isEmpty();
  }
}
