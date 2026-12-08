package com.kovil.system.api;

import java.util.Optional;

/**
 * Runtime view of integration settings for provider adapters. Values come from the control center
 * (encrypted secrets and stored settings). Adapters keep their env fallback when this returns
 * empty, so an unset provider is dormant and the app still boots.
 */
public interface IntegrationCredentials {

  /** Registry toggle {@code integrations.<vendor>.enabled}. Defaults to true. */
  boolean enabled(String vendor);

  /** Decrypted secret for a registry key such as {@code integrations.toss.secret_key}. */
  Optional<String> secret(String key);

  /** Non-secret text for a registry key. Empty when blank. */
  Optional<String> text(String key);

  /** AlimTalk template id for a language and template key, from {@code template_codes}. */
  Optional<String> alimtalkTemplate(String language, String templateKey);
}
