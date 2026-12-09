package com.kovil.translation.internal;

import com.kovil.translation.api.TranslationApi;
import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationProvider;
import com.kovil.translation.api.TranslationProviderException;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Pipeline: validate, cache lookup, mask, provider call, restore, cache. Falls back on failure. */
final class DefaultTranslationApi implements TranslationApi {

  private static final Logger LOG = LoggerFactory.getLogger(DefaultTranslationApi.class);

  static final int MAX_INPUT_CHARS = 2_000;
  static final Set<String> SUPPORTED_LOCALES = Set.of("en", "ko");

  private final TranslationProvider provider;
  private final TranslationCache cache;
  private final IntConsumer charsSent;

  /** {@code charsSent} gets the source length of every provider call, for the usage meter. */
  DefaultTranslationApi(
      TranslationProvider provider, TranslationCache cache, IntConsumer charsSent) {
    this.provider = provider;
    this.cache = cache;
    this.charsSent = charsSent;
  }

  @Override
  public TranslationResult translate(String text, String targetLocale) {
    validate(text, targetLocale);
    if (text.isBlank()) {
      return new TranslationResult(text, Outcome.UNCHANGED);
    }
    TranslationCache.Key key = new TranslationCache.Key(targetLocale, text);
    Optional<String> cached = cache.get(key);
    if (cached.isPresent()) {
      return new TranslationResult(cached.get(), Outcome.CACHED);
    }
    if (!provider.enabled()) {
      return fallback(text, "provider not configured");
    }
    PlaceholderMasker.Masked masked = PlaceholderMasker.mask(text);
    String translated;
    try {
      translated = provider.translate(masked.text(), targetLocale);
    } catch (TranslationProviderException e) {
      LOG.warn("translation provider failed; returning original text", e);
      return fallback(text, "provider failed");
    }
    charsSent.accept(text.length());
    Optional<String> restored = masked.restore(translated);
    if (restored.isEmpty()) {
      LOG.warn("translation dropped or duplicated a placeholder; returning original text");
      return fallback(text, "placeholders damaged");
    }
    cache.put(key, restored.get());
    return new TranslationResult(restored.get(), Outcome.TRANSLATED);
  }

  @Override
  public Optional<String> translateImage(String imageUrl, String targetLocale) {
    if (imageUrl == null || imageUrl.isBlank()) {
      throw new TranslationInputException("image url is required");
    }
    if (!SUPPORTED_LOCALES.contains(targetLocale)) {
      throw new TranslationInputException("unsupported target locale: " + targetLocale);
    }
    if (!provider.enabled()) {
      return Optional.empty();
    }
    try {
      return provider.translateImage(imageUrl, targetLocale);
    } catch (TranslationProviderException e) {
      LOG.warn("image translation failed; keeping original image", e);
      return Optional.empty();
    }
  }

  private static void validate(String text, String targetLocale) {
    if (text == null) {
      throw new TranslationInputException("text is required");
    }
    if (text.length() > MAX_INPUT_CHARS) {
      throw new TranslationInputException("text exceeds " + MAX_INPUT_CHARS + " characters");
    }
    if (!SUPPORTED_LOCALES.contains(targetLocale)) {
      throw new TranslationInputException("unsupported target locale: " + targetLocale);
    }
  }

  private static TranslationResult fallback(String text, String reason) {
    LOG.debug("translation fallback: {}", reason);
    return new TranslationResult(text, Outcome.FALLBACK_ORIGINAL);
  }
}
