package com.kovil.translation.internal;

import com.kovil.translation.api.TranslationProvider;

/** Used when kovil.translation.provider=none. The pipeline never calls it; direct calls fail. */
final class NoTranslationProvider implements TranslationProvider {

  @Override
  public boolean enabled() {
    return false;
  }

  @Override
  public String translate(String text, String targetLocale) {
    throw new IllegalStateException("translation provider not configured");
  }
}
