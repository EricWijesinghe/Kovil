package com.kovil.seller.internal;

import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default translator while no provider is configured: the English text stays empty and the UI shows
 * Korean. shortcut: no real provider wired (Toss-style config gate only), add one under its own
 * provider value when the translation vendor is contracted.
 */
@Component
@ConditionalOnProperty(
    name = "kovil.seller.intro-translation.provider",
    havingValue = "none",
    matchIfMissing = true)
class DormantIntroTranslator implements IntroTranslator {

  @Override
  public Optional<String> toEnglish(String korean) {
    return Optional.empty();
  }
}
