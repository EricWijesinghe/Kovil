package com.kovil.settlement.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class PgFeeMethodTest {

  @Test
  void koreanIssuedCardIsDomestic() {
    assertThat(PgFeeMethod.classify("CARD", "신한카드", null)).contains("DOMESTIC_CARD");
    assertThat(PgFeeMethod.classify("CARD", null, null)).contains("DOMESTIC_CARD");
    assertThat(PgFeeMethod.classify("CARD", "BC카드", Boolean.TRUE)).contains("DOMESTIC_CARD");
  }

  @Test
  void overseasNetworkIssuerIsOverseasCard() {
    for (String brand :
        new String[] {"VISA", "Mastercard", "JCB", "UnionPay", "American Express", "다이너스 클럽"}) {
      assertThat(PgFeeMethod.classify("CARD", brand, null)).contains("OVERSEAS_CARD");
    }
  }

  @Test
  void cardFlaggedNonDomesticIsOverseasEvenWithoutBrand() {
    assertThat(PgFeeMethod.classify("CARD", null, Boolean.FALSE)).contains("OVERSEAS_CARD");
  }

  @Test
  void storedDomesticFlagWinsOverTheBrandLabel() {
    assertThat(PgFeeMethod.classify("CARD", "VISA", Boolean.TRUE)).contains("DOMESTIC_CARD");
  }

  @Test
  void accountPaymentsUseTheBankTransferRate() {
    assertThat(PgFeeMethod.classify("VBANK", null, null)).contains("BANK_TRANSFER");
    assertThat(PgFeeMethod.classify("TRANSFER", null, null)).contains("BANK_TRANSFER");
  }

  @Test
  void unknownOrUnpricedMethodsFallBackToTheDefaultRate() {
    assertThat(PgFeeMethod.classify(null, null, null)).isEqualTo(Optional.empty());
    assertThat(PgFeeMethod.classify("EASY_PAY", null, null)).isEmpty();
    assertThat(PgFeeMethod.classify("PAYPAL", "VISA", Boolean.FALSE)).isEmpty();
  }
}
