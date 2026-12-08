package com.kovil.translation.internal;

import com.kovil.translation.api.TranslationProvider;

/** Default adapter and test double: tags the text with the locale and keeps every placeholder. */
final class FakeTranslationProvider implements TranslationProvider {

  @Override
  public boolean enabled() {
    return true;
  }

  @Override
  public String translate(String text, String targetLocale) {
    return "[" + targetLocale + "] " + text;
  }
}
