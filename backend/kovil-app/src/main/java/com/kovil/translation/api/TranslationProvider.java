package com.kovil.translation.api;

/**
 * Port to a translation vendor. Receives masked text only. Adapters must wrap every vendor failure
 * in {@link TranslationProviderException}; the pipeline falls back to the original text on it.
 */
public interface TranslationProvider {

  /** False when no vendor is configured: the pipeline then returns the original text. */
  boolean enabled();

  /** Translates text, keeping placeholder tokens intact. */
  String translate(String text, String targetLocale);
}
