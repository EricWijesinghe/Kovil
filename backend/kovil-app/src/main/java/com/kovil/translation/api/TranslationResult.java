package com.kovil.translation.api;

/** Translated text plus how it was produced, so the UI can show the original when needed. */
public record TranslationResult(String text, Outcome outcome) {

  public enum Outcome {
    TRANSLATED,
    CACHED,
    /** Provider unavailable or failed, or placeholders were damaged: the original text is shown. */
    FALLBACK_ORIGINAL,
    /** Nothing to translate (blank text). */
    UNCHANGED
  }
}
