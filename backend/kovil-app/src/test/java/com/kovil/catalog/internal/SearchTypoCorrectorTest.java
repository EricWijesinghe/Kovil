package com.kovil.catalog.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SearchTypoCorrectorTest {

  @Test
  void fixesOneLetterSlipInAVocabularyWord() {
    assertThat(SearchTypoCorrector.correct("cardigen")).isEqualTo("cardigan");
  }

  @Test
  void fixesWordsOutsideTheTermTableUsingCatalogTitleWords() {
    assertThat(SearchTypoCorrector.correct("lineh", List.of("linen"))).isEqualTo("linen");
    assertThat(SearchTypoCorrector.correct("lineh")).isNull();
  }

  @Test
  void fixesOnlyTheMisspelledWordInAPhrase() {
    assertThat(SearchTypoCorrector.correct("wool cardigen")).isEqualTo("wool cardigan");
  }

  @Test
  void returnsNullWhenNothingNeedsFixing() {
    assertThat(SearchTypoCorrector.correct("cardigan")).isNull();
    assertThat(SearchTypoCorrector.correct("hanbok jacket wool")).isNull();
  }

  @Test
  void skipsShortWordsThatWouldMatchTooLoosely() {
    assertThat(SearchTypoCorrector.correct("bg")).isNull();
  }

  @Test
  void countsInsertDeleteAndSubstituteAsOneEachOnly() {
    assertThat(SearchTypoCorrector.distance("coat", "coat")).isZero();
    assertThat(SearchTypoCorrector.distance("coats", "coat")).isEqualTo(1);
    assertThat(SearchTypoCorrector.distance("kint", "knit")).isEqualTo(2);
    assertThat(SearchTypoCorrector.distance("", "vest")).isEqualTo(4);
  }
}
