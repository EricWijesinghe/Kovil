package com.kovil.notify.internal;

import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Kakao-approved AlimTalk template codes, per language: {@code
 * kovil.notify.alimtalk.templates.ko.ORDER_SHIPPED}. A missing code means "not approved here": the
 * chain skips ALIMTALK and falls back to SMS.
 */
@ConfigurationProperties(prefix = "kovil.notify.alimtalk")
public record AlimtalkTemplates(Map<String, Map<TemplateKey, String>> templates) {

  public AlimtalkTemplates {
    templates = templates == null ? Map.of() : Map.copyOf(templates);
  }

  Optional<String> code(TemplateKey key, String locale) {
    String language = TemplateCatalog.language(locale);
    return Optional.ofNullable(templates.getOrDefault(language, Map.of()).get(key));
  }
}
