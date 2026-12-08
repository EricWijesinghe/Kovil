package com.kovil.integration;

import com.kovil.system.api.IntegrationCredentials;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory control-center credentials for adapter tests. Blank text reads as absent, like prod.
 */
public final class FakeIntegrationCredentials implements IntegrationCredentials {

  private final Map<String, String> secrets = new HashMap<>();
  private final Map<String, String> texts = new HashMap<>();
  private final Map<String, String> templates = new HashMap<>();
  private final Map<String, Boolean> enabled = new HashMap<>();

  public FakeIntegrationCredentials secret(String key, String value) {
    secrets.put(key, value);
    return this;
  }

  public FakeIntegrationCredentials text(String key, String value) {
    texts.put(key, value);
    return this;
  }

  public FakeIntegrationCredentials template(String languageAndKey, String code) {
    templates.put(languageAndKey, code);
    return this;
  }

  public FakeIntegrationCredentials disable(String vendor) {
    enabled.put(vendor, false);
    return this;
  }

  @Override
  public boolean enabled(String vendor) {
    return enabled.getOrDefault(vendor, true);
  }

  @Override
  public Optional<String> secret(String key) {
    return Optional.ofNullable(secrets.get(key));
  }

  @Override
  public Optional<String> text(String key) {
    return Optional.ofNullable(texts.get(key)).filter(v -> !v.isBlank());
  }

  @Override
  public Optional<String> alimtalkTemplate(String language, String templateKey) {
    return Optional.ofNullable(templates.get(language + "." + templateKey));
  }
}
