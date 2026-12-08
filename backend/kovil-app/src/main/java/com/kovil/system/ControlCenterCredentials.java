package com.kovil.system;

import com.kovil.system.api.IntegrationCredentials;
import com.kovil.system.registry.SettingRegistry;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Resolves adapter credentials from the registry and the encrypted secret store. Reads go through
 * the repository, not SettingsService: SettingsService sits in a constructor cycle with the OTP and
 * SMS senders that call this class.
 */
@Component
class ControlCenterCredentials implements IntegrationCredentials {

  static final String TEMPLATE_CODES = "integrations.solapi.template_codes";

  private final SettingsRepository settings;
  private final SettingRegistry registry;
  private final IntegrationSecrets secrets;

  ControlCenterCredentials(
      SettingsRepository settings, SettingRegistry registry, IntegrationSecrets secrets) {
    this.settings = settings;
    this.registry = registry;
    this.secrets = secrets;
  }

  @Override
  public boolean enabled(String vendor) {
    return value("integrations." + vendor + ".enabled").asBoolean(true);
  }

  @Override
  public Optional<String> secret(String key) {
    return secrets.secret(key);
  }

  @Override
  public Optional<String> text(String key) {
    String value = value(key).asString("");
    return value.isBlank() ? Optional.empty() : Optional.of(value);
  }

  @Override
  public Optional<String> alimtalkTemplate(String language, String templateKey) {
    String code = value(TEMPLATE_CODES).path(language + "." + templateKey).asString("");
    return code.isBlank() ? Optional.empty() : Optional.of(code);
  }

  /**
   * Stored value, else env seed, else compiled default: the same chain as SettingsService.resolve.
   */
  private JsonNode value(String key) {
    JsonNode stored = settings.find(key).map(Setting::value).orElse(null);
    return registry.resolve(key, stored).value();
  }
}
