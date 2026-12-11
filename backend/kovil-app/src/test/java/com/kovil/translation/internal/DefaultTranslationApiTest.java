package com.kovil.translation.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.translation.api.TranslationInputException;
import com.kovil.translation.api.TranslationProvider;
import com.kovil.translation.api.TranslationProviderException;
import com.kovil.translation.api.TranslationResult;
import com.kovil.translation.api.TranslationResult.Outcome;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class DefaultTranslationApiTest {

  /** Records what the provider received and replies with a scripted result. */
  static final class RecordingProvider implements TranslationProvider {
    final List<String> received = new ArrayList<>();
    // Test double: fields are read directly by the tests below.
    boolean enabled = true;
    RuntimeException failure;
    UnaryOperator<String> reply = text -> "[ko] " + text;

    @Override
    public boolean enabled() {
      return enabled;
    }

    @Override
    public String translate(String text, String targetLocale) {
      received.add(text);
      if (failure != null) {
        throw failure;
      }
      return reply.apply(text);
    }
  }

  private static DefaultTranslationApi api(RecordingProvider provider) {
    return new DefaultTranslationApi(provider, new TranslationCache(), chars -> {});
  }

  @Test
  void sendsMaskedTextAndRestoresPersonalData() {
    var provider = new RecordingProvider();

    TranslationResult result = api(provider).translate("Call 010-1234-5678", "ko");

    assertThat(provider.received.get(0)).doesNotContain("010-1234-5678");
    assertThat(result.text()).isEqualTo("[ko] Call 010-1234-5678");
    assertThat(result.outcome()).isEqualTo(Outcome.TRANSLATED);
  }

  @Test
  void secondCallIsServedFromCache() {
    var provider = new RecordingProvider();
    DefaultTranslationApi translation = api(provider);

    translation.translate("Soft shirt", "en");
    TranslationResult again = translation.translate("Soft shirt", "en");

    assertThat(again.outcome()).isEqualTo(Outcome.CACHED);
    assertThat(provider.received).hasSize(1);
  }

  @Test
  void cacheKeyIncludesTargetLocale() {
    var provider = new RecordingProvider();
    DefaultTranslationApi translation = api(provider);

    translation.translate("Soft shirt", "en");
    TranslationResult ko = translation.translate("Soft shirt", "ko");

    assertThat(ko.outcome()).isEqualTo(Outcome.TRANSLATED);
    assertThat(provider.received).hasSize(2);
  }

  @Test
  void fallsBackToOriginalWhenProviderFails() {
    var provider = new RecordingProvider();
    provider.failure = new TranslationProviderException("vendor down", null);

    TranslationResult result = api(provider).translate("Soft shirt", "ko");

    assertThat(result).isEqualTo(new TranslationResult("Soft shirt", Outcome.FALLBACK_ORIGINAL));
  }

  @Test
  void failedTranslationIsNotCached() {
    var provider = new RecordingProvider();
    provider.failure = new TranslationProviderException("vendor down", null);
    DefaultTranslationApi translation = api(provider);
    translation.translate("Soft shirt", "ko");

    provider.failure = null;
    TranslationResult retry = translation.translate("Soft shirt", "ko");

    assertThat(retry.outcome()).isEqualTo(Outcome.TRANSLATED);
  }

  @Test
  void fallsBackWhenProviderIsDisabled() {
    var provider = new RecordingProvider();
    provider.enabled = false;

    TranslationResult result = api(provider).translate("Soft shirt", "ko");

    assertThat(result.outcome()).isEqualTo(Outcome.FALLBACK_ORIGINAL);
    assertThat(provider.received).isEmpty();
  }

  @Test
  void fallsBackWhenProviderDamagesPlaceholders() {
    var provider = new RecordingProvider();
    provider.reply = text -> "dropped";

    TranslationResult result = api(provider).translate("Size 42 and 19,000", "ko");

    assertThat(result)
        .isEqualTo(new TranslationResult("Size 42 and 19,000", Outcome.FALLBACK_ORIGINAL));
  }

  @Test
  void blankTextIsReturnedWithoutCallingProvider() {
    var provider = new RecordingProvider();

    TranslationResult result = api(provider).translate("   ", "en");

    assertThat(result.outcome()).isEqualTo(Outcome.UNCHANGED);
    assertThat(provider.received).isEmpty();
  }

  @Test
  void rejectsOversizeInputExplicitly() {
    var provider = new RecordingProvider();
    String oversize = "a".repeat(DefaultTranslationApi.MAX_INPUT_CHARS + 1);

    assertThatThrownBy(() -> api(provider).translate(oversize, "en"))
        .isInstanceOf(TranslationInputException.class)
        .hasMessageContaining("exceeds");
    assertThat(provider.received).isEmpty();
  }

  @Test
  void rejectsUnsupportedLocale() {
    assertThatThrownBy(() -> api(new RecordingProvider()).translate("Hi", "fr"))
        .isInstanceOf(TranslationInputException.class);
  }

  @Test
  void acceptsEveryAppLocaleIncludingChineseHans() {
    for (String locale : com.kovil.translation.api.SupportedLocales.CODES) {
      assertThat(api(new RecordingProvider()).translate("Hi", locale).outcome())
          .isEqualTo(Outcome.TRANSLATED);
    }
    assertThat(api(new RecordingProvider()).translate("Hi", "zh-Hans").text()).isEqualTo("[ko] Hi");
  }

  @Test
  void rejectsNullText() {
    assertThatThrownBy(() -> api(new RecordingProvider()).translate(null, "en"))
        .isInstanceOf(TranslationInputException.class);
  }
}
