package com.kovil.seller.internal;

import java.util.Optional;

/** Korean store introduction to English. Empty when the provider is dormant. */
interface IntroTranslator {

  Optional<String> toEnglish(String korean);
}
