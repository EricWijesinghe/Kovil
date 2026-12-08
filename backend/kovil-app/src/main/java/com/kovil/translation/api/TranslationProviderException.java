package com.kovil.translation.api;

/** A vendor call failed. The pipeline logs it and returns the original text. */
public class TranslationProviderException extends RuntimeException {

  public TranslationProviderException(String message, Throwable cause) {
    super(message, cause);
  }
}
