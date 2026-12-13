package com.kovil.survey.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import com.kovil.survey.api.SurveyDtos.StyleSurveyRequest;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class StyleSurveyRulesTest {

  private static final List<String> TWO_STYLES = List.of("minimal", "lovely");

  private static StyleSurveyRequest full() {
    return new StyleSurveyRequest(TWO_STYLES, List.of("outer"), "US", "4-6", 30_000L, 90_000L);
  }

  private static StyleSurveyRequest styles(List<String> styles) {
    return new StyleSurveyRequest(styles, null, null, null, null, null);
  }

  @Test
  void acceptsCompleteAnswers() {
    var view = StyleSurveyRules.validate(full());

    assertThat(view.styles()).containsExactly("minimal", "lovely");
    assertThat(view.sizeSystem()).isEqualTo("US");
    assertThat(view.budgetMaxKrw()).isEqualTo(90_000L);
  }

  @Test
  void acceptsPantsWaistAndOptionalHeight() {
    var request =
        new StyleSurveyRequest(TWO_STYLES, null, "US", "4-6", null, null, "26", 165);

    var view = StyleSurveyRules.validate(request);

    assertThat(view.waist()).isEqualTo("26");
    assertThat(view.heightCm()).isEqualTo(165);
  }

  @Test
  void waistNeedsASizeSystemAndAShortCode() {
    assertThatThrownBy(
            () ->
                StyleSurveyRules.validate(
                    new StyleSurveyRequest(TWO_STYLES, null, null, null, null, null, "26", null)))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(
            () ->
                StyleSurveyRules.validate(
                    new StyleSurveyRequest(
                        TWO_STYLES, null, "US", null, null, null, "x".repeat(13), null)))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void heightMustBeARealisticCentimetreValue() {
    assertThatThrownBy(
            () ->
                StyleSurveyRules.validate(
                    new StyleSurveyRequest(TWO_STYLES, null, null, null, null, null, null, 99)))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(
            () ->
                StyleSurveyRules.validate(
                    new StyleSurveyRequest(TWO_STYLES, null, null, null, null, null, null, 251)))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void skippedStepsAreNullOrEmpty() {
    var view = StyleSurveyRules.validate(styles(List.of("street", "casual")));

    assertThat(view.categories()).isEmpty();
    assertThat(view.sizeSystem()).isNull();
    assertThat(view.budgetMinKrw()).isNull();
    assertThat(view.waist()).isNull();
    assertThat(view.heightCm()).isNull();
  }

  @Test
  void dedupesRepeatedStyles() {
    var view = StyleSurveyRules.validate(styles(List.of("street", "street", "office")));

    assertThat(view.styles()).containsExactly("street", "office");
  }

  @Test
  void rejectsFewerThanTwoStyles() {
    assertInvalid(styles(List.of("minimal")));
    assertInvalid(styles(null));
  }

  @Test
  void rejectsMoreThanSixStyles() {
    assertInvalid(
        styles(List.of("minimal", "street", "lovely", "casual", "office", "vintage", "outer")));
  }

  @Test
  void rejectsUnknownOrNullChoices() {
    assertInvalid(styles(Arrays.asList("minimal", null)));
    assertInvalid(styles(List.of("minimal", "grunge")));
    assertInvalid(
        new StyleSurveyRequest(
            List.of("minimal", "street"), List.of("boats"), null, null, null, null));
  }

  @Test
  void rejectsUnsupportedSizeSystemAndOrphanSize() {
    assertInvalid(new StyleSurveyRequest(TWO_STYLES, null, "CN", "4", null, null));
    assertInvalid(new StyleSurveyRequest(TWO_STYLES, null, null, "4", null, null));
    assertInvalid(new StyleSurveyRequest(TWO_STYLES, null, "US", "   ", null, null));
  }

  @Test
  void budgetIsBothOrNeitherAndOrdered() {
    assertInvalid(new StyleSurveyRequest(TWO_STYLES, null, null, null, 30_000L, null));
    assertInvalid(new StyleSurveyRequest(TWO_STYLES, null, null, null, 90_000L, 30_000L));
    assertInvalid(new StyleSurveyRequest(TWO_STYLES, null, null, null, -1L, 10L));
    assertInvalid(new StyleSurveyRequest(TWO_STYLES, null, null, null, 0L, 10_000_001L));
  }

  private static void assertInvalid(StyleSurveyRequest request) {
    assertThatThrownBy(() -> StyleSurveyRules.validate(request)).isInstanceOf(ApiException.class);
  }
}
