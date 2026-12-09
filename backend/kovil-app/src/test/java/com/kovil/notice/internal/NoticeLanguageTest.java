package com.kovil.notice.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NoticeLanguageTest {

  @Test
  void koreanReadersGetTheOriginal() {
    assertThat(NoticeLanguage.pick("ko-KR", "설 연휴 안내", "Lunar notice")).isEqualTo("설 연휴 안내");
  }

  @Test
  void otherLocalesGetTheEnglishTranslation() {
    assertThat(NoticeLanguage.pick("vi", "설 연휴 안내", "Lunar notice")).isEqualTo("Lunar notice");
    assertThat(NoticeLanguage.pick("en", "설 연휴 안내", "Lunar notice")).isEqualTo("Lunar notice");
  }

  @Test
  void missingTranslationFallsBackToKorean() {
    assertThat(NoticeLanguage.pick("ja", "설 연휴 안내", null)).isEqualTo("설 연휴 안내");
  }

  @Test
  void blankLocaleIsNotKorean() {
    assertThat(NoticeLanguage.isKorean(" ")).isFalse();
    assertThat(NoticeLanguage.isKorean(null)).isFalse();
  }
}
