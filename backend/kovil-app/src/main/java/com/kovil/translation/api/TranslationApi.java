package com.kovil.translation.api;

import java.util.Optional;

/** Public facade: other modules (chat, UGC) translate through this only. */
public interface TranslationApi {

  /**
   * Translates text to the target locale (one of {@link SupportedLocales#CODES}).
   *
   * @throws TranslationInputException for null, oversize or unsupported-locale input
   */
  TranslationResult translate(String text, String targetLocale);

  /**
   * Translated image URL for text inside an image, or empty when no translated image exists (the
   * provider is dormant or failed). Callers then keep the original image.
   *
   * @throws TranslationInputException for null or unsupported-locale input
   */
  Optional<String> translateImage(String imageUrl, String targetLocale);
}
