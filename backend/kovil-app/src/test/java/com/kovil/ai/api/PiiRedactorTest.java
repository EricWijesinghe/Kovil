package com.kovil.ai.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PiiRedactorTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "연락처 010-1234-5678 입니다|연락처 [PHONE] 입니다",
        "call 010 1234 5678 now|call [PHONE] now",
        "01012345678|[PHONE]",
        "+82 10-2345-6789|[PHONE]",
        "+82-10-2345-6789 로 연락|[PHONE] 로 연락",
        "02-123-4567|[PHONE]",
        "031-1234-5678|[PHONE]",
        "buyer.kim+x@mail.example.co.kr|[EMAIL]",
        "주소 900101-1234567 확인|주소 [RRN] 확인",
        "9001011234567|[RRN]",
        "rrn 900101 1234567|rrn [RRN]",
        "외국인 등록 900101-5234567|외국인 등록 [RRN]",
        "card 4111 1111 1111 1111|card [CARD]",
        "4111-1111-1111-1111|[CARD]",
        "5500000000000004|[CARD]",
        "계좌번호 110-123-456789 입금|[BANK_ACCOUNT] 입금",
        "account no: 1234567890|[BANK_ACCOUNT]",
        "3333-01-1234567|[CARD]",
        "서울특별시 강남구 테헤란로 123|[ADDRESS]",
        "경기도 성남시 분당구 판교로 12-3 배송|[ADDRESS] 배송",
        "서울시 마포구 월드컵북로 396|[ADDRESS]",
        "역삼동 123-4번지|[ADDRESS]",
        "101동 1203호 수령|[ADDRESS] 수령",
        "성수동 10번지|[ADDRESS]",
      })
  void masksPersonalData(String raw, String expected) {
    assertThat(PiiRedactor.redact(raw)).isEqualTo(expected);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Cotton tee, size M",
        "검정 후드티",
        "áo khoác 2024",
        "黑色卫衣",
        "order 12345 ships",
        "배송일 2026-12-07",
        "shirt 2 pcs, price 39000",
        "사이즈 L 색상 블랙",
      })
  void leavesOrdinaryTextUntouched(String raw) {
    assertThat(PiiRedactor.redact(raw)).isEqualTo(raw);
  }

  @Test
  void nullBecomesEmptyAndNeverThrows() {
    assertThat(PiiRedactor.redact(null)).isEmpty();
  }

  @Test
  void masksEverySensitiveValueInOneMessage() {
    String out =
        PiiRedactor.redact(
            "call 010-1234-5678 or a@b.co, rrn 900101-1234567, card 4111 1111 1111 1111,"
                + " ship to 서울특별시 강남구 테헤란로 123");

    assertThat(out)
        .doesNotContain("1234-5678", "a@b.co", "900101", "4111", "테헤란로")
        .isEqualTo("call [PHONE] or [EMAIL], rrn [RRN], card [CARD], ship to [ADDRESS]");
  }
}
