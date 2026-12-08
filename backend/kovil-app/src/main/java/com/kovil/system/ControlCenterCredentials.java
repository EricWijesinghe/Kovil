package com.kovil.system;

import com.kovil.system.api.IntegrationCredentials;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Resolves adapter credentials from the registry and the encrypted secret store. */
@Component
class ControlCenterCredentials implements IntegrationCredentials {

  static final String TEMPLATE_CODES = "integrations.solapi.template_codes";

  private final SettingsService settings;
  private final IntegrationSecrets secrets;

  ControlCenterCredentials(SettingsService settings, IntegrationSecrets secrets) {
    this.settings = settings;
    this.secrets = secrets;
  }

  @Override
  public boolean enabled(String vendor) {
    return settings.resolveBool("integrations." + vendor + ".enabled");
  }

  @Override
  public Optional<String> secret(String key) {
    return secrets.secret(key);
  }

  @Override
  public Optional<String> text(String key) {
    String value = settings.resolveText(key);
    return value.isBlank() ? Optional.empty() : Optional.of(value);
  }

  @Override
  public Optional<String> alimtalkTemplate(String language, String templateKey) {
    JsonNode codes = settings.resolve(TEMPLATE_CODES).value();
    String code = codes.path(language + "." + templateKey).asString("");
    return code.isBlank() ? Optional.empty() : Optional.of(code);
  }
}
