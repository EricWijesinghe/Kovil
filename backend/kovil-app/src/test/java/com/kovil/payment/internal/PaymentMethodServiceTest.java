package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.payment.api.PaymentMethodDtos.MethodOption;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PaymentMethodServiceTest {

  private static final List<MethodOption> OPTIONS =
      List.of(new MethodOption("KOREAN_CARD", 300), new MethodOption("KAKAO_PAY", null));

  @Test
  void preselectsLastUsedWhenStillEnabled() {
    assertThat(PaymentMethodService.preselect(OPTIONS, "KAKAO_PAY")).isEqualTo("KAKAO_PAY");
  }

  @Test
  void fallsBackToFirstEnabledWhenLastUsedIsDisabledOrMissing() {
    assertThat(PaymentMethodService.preselect(OPTIONS, "PAYPAL")).isEqualTo("KOREAN_CARD");
    assertThat(PaymentMethodService.preselect(OPTIONS, null)).isEqualTo("KOREAN_CARD");
  }

  @Test
  void defaultsToOverseasCardWhenEnabledAndNoLastUsed() {
    List<MethodOption> withOverseas =
        List.of(new MethodOption("KOREAN_CARD", 300), new MethodOption("OVERSEAS_CARD", 300));
    assertThat(PaymentMethodService.preselect(withOverseas, null)).isEqualTo("OVERSEAS_CARD");
    assertThat(PaymentMethodService.preselect(withOverseas, "PAYPAL")).isEqualTo("OVERSEAS_CARD");
    assertThat(PaymentMethodService.preselect(withOverseas, "KOREAN_CARD"))
        .isEqualTo("KOREAN_CARD");
  }

  @Test
  void preselectIsNullWhenNothingEnabled() {
    assertThat(PaymentMethodService.preselect(List.of(), "KAKAO_PAY")).isNull();
  }

  @Test
  void listForCarriesPgFeeAndLastUsedPreselection() {
    var repo = mock(PaymentMethodRepository.class);
    when(repo.enabledOptions())
        .thenReturn(
            List.of(
                new PaymentMethodRepository.Option("KOREAN_CARD", 300),
                new PaymentMethodRepository.Option("KAKAO_PAY", null)));
    when(repo.lastUsed(7L)).thenReturn(Optional.of("KAKAO_PAY"));

    var list = new PaymentMethodService(repo).listFor(7L);

    assertThat(list.methods()).containsExactly(OPTIONS.get(0), OPTIONS.get(1));
    assertThat(list.preselected()).isEqualTo("KAKAO_PAY");
  }

  @Test
  void rejectsDisabledMethodWithoutSaving() {
    var repo = mock(PaymentMethodRepository.class);
    when(repo.isEnabled("PAYPAL")).thenReturn(false);
    var service = new PaymentMethodService(repo);

    assertThatThrownBy(() -> service.rememberLastUsed(7L, "PAYPAL"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).saveLastUsed(7L, "PAYPAL");
  }

  @Test
  void savesEnabledLastUsedMethod() {
    var repo = mock(PaymentMethodRepository.class);
    when(repo.isEnabled("KAKAO_PAY")).thenReturn(true);

    new PaymentMethodService(repo).rememberLastUsed(7L, "KAKAO_PAY");

    verify(repo).saveLastUsed(7L, "KAKAO_PAY");
  }
}
