package com.kovil.shared.config;

import java.util.Optional;

/**
 * Read-only port for non-secret runtime values the developer console owns (for example a CDN base
 * URL). Lives in shared so modules that system depends on can read console values without a module
 * cycle. Implemented by the system module's control-center credentials.
 */
public interface RuntimeText {

  /** Non-secret text for a registry key. Empty when blank or unset. */
  Optional<String> text(String key);
}
