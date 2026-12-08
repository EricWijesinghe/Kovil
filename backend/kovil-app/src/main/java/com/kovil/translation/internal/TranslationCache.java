package com.kovil.translation.internal;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** In-process cache of translated text keyed by source text and target locale. */
final class TranslationCache {

  /** shortcut: whole-cache flush at the cap, not LRU; add a bounded LRU when traffic grows. */
  static final int MAX_ENTRIES = 10_000;

  record Key(String targetLocale, String sourceText) {}

  private final Map<Key, String> entries = new ConcurrentHashMap<>();

  Optional<String> get(Key key) {
    return Optional.ofNullable(entries.get(key));
  }

  void put(Key key, String translated) {
    if (entries.size() >= MAX_ENTRIES) {
      entries.clear();
    }
    entries.put(key, translated);
  }
}
