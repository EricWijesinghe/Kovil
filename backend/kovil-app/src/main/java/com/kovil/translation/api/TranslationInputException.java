package com.kovil.translation.api;

/** Rejected input: missing text, oversize text or an unsupported target locale. */
public class TranslationInputException extends RuntimeException {

  public TranslationInputException(String message) {
    super(message);
  }
}
