package com.kovil.translation.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationProvider;
import com.kovil.translation.api.TranslationProviderException;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DefaultTranslationApiImageTest {

  /** Image-capable provider double: returns a fixed translated URL or fails on demand. */
  static final class ImageProvider implements TranslationProvider {
    boolean enabled = true;
    boolean fail;

    @Override
    public boolean enabled() {
      return enabled;
    }

    @Override
    public String translate(String text, String targetLocale) {
      return text;
    }

    @Override
    public Optional<String> translateImage(String imageUrl, String targetLocale) {
      if (fail) {
        throw new TranslationProviderException("vendor down", null);
      }
      return Optional.of(imageUrl + "?lang=" + targetLocale);
    }
  }

  private static DefaultTranslationApi api(TranslationProvider provider) {
    return new DefaultTranslationApi(provider, new TranslationCache(), chars -> {});
  }

  @Test
  void returnsTranslatedImageUrlFromProvider() {
    assertThat(api(new ImageProvider()).translateImage("https://cdn/a.jpg", "en"))
        .contains("https://cdn/a.jpg?lang=en");
  }

  @Test
  void dormantProviderKeepsOriginalImage() {
    var provider = new ImageProvider();
    provider.enabled = false;

    assertThat(api(provider).translateImage("https://cdn/a.jpg", "en")).isEmpty();
  }

  @Test
  void providerFailureKeepsOriginalImage() {
    var provider = new ImageProvider();
    provider.fail = true;

    assertThat(api(provider).translateImage("https://cdn/a.jpg", "en")).isEmpty();
  }

  @Test
  void rejectsBlankUrlAndUnsupportedLocale() {
    var facade = api(new ImageProvider());

    assertThatThrownBy(() -> facade.translateImage(" ", "en"))
        .isInstanceOf(TranslationInputException.class);
    assertThatThrownBy(() -> facade.translateImage("https://cdn/a.jpg", "fr"))
        .isInstanceOf(TranslationInputException.class);
  }
}
