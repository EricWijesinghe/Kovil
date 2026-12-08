package com.kovil.translation.api;

/** Public facade: other modules (chat, UGC) translate through this only. */
public interface TranslationApi {

  /**
   * Translates text to the target locale ("en" or "ko").
   *
   * @throws TranslationInputException for null, oversize or unsupported-locale input
   */
  TranslationResult translate(String text, String targetLocale);
}
