package com.kovil.payment.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.payment.api.PaymentMethodDtos.MethodOption;
import com.kovil.shared.web.ApiException;
import com.kovil.system.api.FeatureFlags;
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

  private static FeatureFlags flagsWithPhase2(boolean on) {
    var flags = mock(FeatureFlags.class);
    when(flags.isEnabled(eq(PaymentMethodService.PHASE2_METHODS_FLAG), any())).thenReturn(on);
    return flags;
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

    var list = new PaymentMethodService(repo, flagsWithPhase2(true)).listFor(7L);

    assertThat(list.methods()).containsExactly(OPTIONS.get(0), OPTIONS.get(1));
    assertThat(list.preselected()).isEqualTo("KAKAO_PAY");
  }

  @Test
  void rejectsDisabledMethodWithoutSaving() {
    var repo = mock(PaymentMethodRepository.class);
    when(repo.isEnabled("PAYPAL")).thenReturn(false);
    var service = new PaymentMethodService(repo, flagsWithPhase2(false));

    assertThatThrownBy(() -> service.rememberLastUsed(7L, "PAYPAL"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).saveLastUsed(7L, "PAYPAL");
  }

  @Test
  void savesEnabledLastUsedMethod() {
    var repo = mock(PaymentMethodRepository.class);
    when(repo.isEnabled("KAKAO_PAY")).thenReturn(true);

    new PaymentMethodService(repo, flagsWithPhase2(true)).rememberLastUsed(7L, "KAKAO_PAY");

    verify(repo).saveLastUsed(7L, "KAKAO_PAY");
  }

  @Test
  void offersBankTransferInMvpAsAccountTransfer() {
    var repo = mock(PaymentMethodRepository.class);
    when(repo.enabledOptions())
        .thenReturn(
            List.of(
                new PaymentMethodRepository.Option("KOREAN_CARD", 300),
                new PaymentMethodRepository.Option("BANK_TRANSFER", null)));

    var list = new PaymentMethodService(repo, flagsWithPhase2(false)).listFor(7L);

    assertThat(list.methods())
        .extracting(MethodOption::method)
        .containsExactly("KOREAN_CARD", "BANK_TRANSFER");
  }

  @Test
  void hidesPhase2MethodsWhileFlagIsOff() {
    var repo = mock(PaymentMethodRepository.class);
    when(repo.enabledOptions())
        .thenReturn(
            List.of(
                new PaymentMethodRepository.Option("OVERSEAS_CARD", 300),
                new PaymentMethodRepository.Option("KAKAO_PAY", null),
                new PaymentMethodRepository.Option("NAVER_PAY", null),
                new PaymentMethodRepository.Option("TOSS_PAY", null),
                new PaymentMethodRepository.Option("PAYPAL", null)));
    when(repo.lastUsed(7L)).thenReturn(Optional.of("KAKAO_PAY"));

    var list = new PaymentMethodService(repo, flagsWithPhase2(false)).listFor(7L);

    assertThat(list.methods()).extracting(MethodOption::method).containsExactly("OVERSEAS_CARD");
    assertThat(list.preselected()).isEqualTo("OVERSEAS_CARD");
  }

  @Test
  void rejectsPhase2MethodAsLastUsedWhileFlagIsOff() {
    var repo = mock(PaymentMethodRepository.class);
    when(repo.isEnabled("KAKAO_PAY")).thenReturn(true);
    var service = new PaymentMethodService(repo, flagsWithPhase2(false));

    assertThatThrownBy(() -> service.rememberLastUsed(7L, "KAKAO_PAY"))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).saveLastUsed(7L, "KAKAO_PAY");
  }

  @Test
  void remembersBankTransferInMvp() {
    var repo = mock(PaymentMethodRepository.class);
    when(repo.isEnabled("BANK_TRANSFER")).thenReturn(true);

    new PaymentMethodService(repo, flagsWithPhase2(false)).rememberLastUsed(7L, "BANK_TRANSFER");

    verify(repo).saveLastUsed(7L, "BANK_TRANSFER");
  }
}
