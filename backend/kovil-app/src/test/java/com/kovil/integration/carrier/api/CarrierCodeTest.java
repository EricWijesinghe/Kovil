package com.kovil.integration.carrier.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class CarrierCodeTest {

  @ParameterizedTest
  @EnumSource(CarrierCode.class)
  void wireCodeIsTheLowercaseNameAndParsesBack(CarrierCode carrier) {
    assertThat(carrier.wireCode()).isEqualTo(carrier.name().toLowerCase(java.util.Locale.ROOT));
    assertThat(CarrierCode.parse(carrier.wireCode())).contains(carrier);
    assertThat(CarrierCode.parse(carrier.name())).contains(carrier);
  }

  @ParameterizedTest
  @EnumSource(CarrierCode.class)
  void everyCarrierHasKoreanAndEnglishLabels(CarrierCode carrier) {
    assertThat(carrier.labelKo()).isNotBlank();
    assertThat(carrier.labelEn()).isNotBlank();
    assertThat(CarrierCode.parse(carrier.labelKo())).contains(carrier);
  }

  @ParameterizedTest
  @CsvSource({
    "cj, CJ_LOGISTICS",
    "CJ, CJ_LOGISTICS",
    "' cj ', CJ_LOGISTICS",
    "CJ대한통운, CJ_LOGISTICS",
    "대한통운, CJ_LOGISTICS",
    "cj-logistics, CJ_LOGISTICS",
    "한진택배, HANJIN",
    "롯데택배, LOTTE",
    "lotte_global, LOTTE",
    "우체국, EPOST",
    "koreapost, EPOST",
    "로젠, LOGEN",
    "경동, KDEXP",
    "kyungdong, KDEXP",
    "대신, DAESIN",
    "일양, ILYANG"
  })
  void knownAliasesNormalise(String raw, CarrierCode expected) {
    assertThat(CarrierCode.parse(raw)).contains(expected);
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"  ", "fedex", "ups", "cjj", "CJ_LOGISTICSX"})
  void unknownCodesDoNotParse(String raw) {
    assertThat(CarrierCode.parse(raw)).isEmpty();
  }
}
