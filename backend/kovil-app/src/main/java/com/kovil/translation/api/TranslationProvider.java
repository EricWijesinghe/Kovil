package com.kovil.translation.api;

import java.util.Optional;

/**
 * Port to a translation vendor. Receives masked text only. Adapters must wrap every vendor failure
 * in {@link TranslationProviderException}; the pipeline falls back to the original text on it.
 */
public interface TranslationProvider {

  /** False when no vendor is configured: the pipeline then returns the original text. */
  boolean enabled();

  /** Translates text, keeping placeholder tokens intact. */
  String translate(String text, String targetLocale);

  /**
   * Translates the text inside an image and returns the URL of the translated image. Empty when the
   * vendor has no image pipeline, so the original image is shown.
   */
  default Optional<String> translateImage(String imageUrl, String targetLocale) {
    return Optional.empty();
  }
}
