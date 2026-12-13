package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.seller.api.SellerShippingFees.ShippingQuote;
import com.kovil.seller.api.SellerStoreDtos.StoreSettingsDraft;
import com.kovil.seller.api.SellerStoreDtos.StoreSettingsView;
import com.kovil.shared.web.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StoreSettingsServiceTest {

  private static final long SELLER = 7L;

  private SellerRepository sellers;
  private StoreSettingsRepository store;
  private FakeTranslator translator;
  private StoreSettingsService service;

  /** Fake translation provider: records calls and returns a canned English text. */
  static final class FakeTranslator implements IntroTranslator {
    int calls;
    RuntimeException failure;

    @Override
    public Optional<String> toEnglish(String korean) {
      calls++;
      if (failure != null) {
        throw failure;
      }
      return Optional.of("EN:" + korean);
    }
  }

  @BeforeEach
  void setUp() {
    sellers = mock(SellerRepository.class);
    store = mock(StoreSettingsRepository.class);
    translator = new FakeTranslator();
    service = new StoreSettingsService(sellers, store, translator);
    when(sellers.profileExistsForUser(SELLER)).thenReturn(true);
  }

  private static StoreSettingsDraft draft(String intro, Long fee, Long threshold, String phone) {
    return new StoreSettingsDraft(intro, fee, threshold, "서울 성동구 1", 3_000L, phone, null);
  }

  @Test
  void nonSellerIsForbiddenBeforeAnyWrite() {
    when(sellers.profileExistsForUser(SELLER)).thenReturn(false);

    assertThatThrownBy(() -> service.update(SELLER, draft("hi", 0L, null, "")))
        .isInstanceOf(ApiException.class);
    verify(store, never()).upsert(anyLong(), any());
  }

  @Test
  void newIntroIsTranslatedAndStored() {
    when(store.find(SELLER)).thenReturn(Optional.empty());

    service.update(SELLER, draft("  매일 입기 좋은 울  ", 3_000L, 50_000L, "010-2345-6789"));

    verify(store)
        .upsert(
            eq(SELLER),
            org.mockito.ArgumentMatchers.argThat(
                v ->
                    v.introKo().equals("매일 입기 좋은 울")
                        && v.introEn().equals("EN:매일 입기 좋은 울")
                        && v.shippingFeeKrw() == 3_000L
                        && v.freeShippingMinKrw() == 50_000L
                        && v.alimtalkPhone().equals("01023456789")));
    assertThat(translator.calls).isEqualTo(1);
  }

  @Test
  void unchangedIntroKeepsExistingTranslationWithoutCallingProvider() {
    StoreSettingsView current = new StoreSettingsView("소개", "Intro", 0L, null, "", 0L, "", 2, null);
    when(store.find(SELLER)).thenReturn(Optional.of(current));

    service.update(SELLER, draft("소개", 0L, null, ""));

    assertThat(translator.calls).isZero();
    verify(store)
        .upsert(eq(SELLER), org.mockito.ArgumentMatchers.argThat(v -> v.introEn().equals("Intro")));
  }

  @Test
  void dormantOrFailingTranslatorStillSavesKoreanText() {
    when(store.find(SELLER)).thenReturn(Optional.empty());
    translator.failure = new IllegalStateException("provider down");

    service.update(SELLER, draft("소개", 0L, null, ""));

    verify(store)
        .upsert(
            eq(SELLER),
            org.mockito.ArgumentMatchers.argThat(
                v -> v.introKo().equals("소개") && v.introEn().isEmpty()));
  }

  @Test
  void dispatchDeadlineDefaultsToTwoBusinessDaysAndIsBounded() {
    when(store.find(SELLER)).thenReturn(Optional.empty());

    service.update(SELLER, draft("소개", 0L, null, ""));
    verify(store)
        .upsert(
            eq(SELLER), org.mockito.ArgumentMatchers.argThat(v -> v.dispatchDeadlineDays() == 2));

    StoreSettingsDraft seven = new StoreSettingsDraft("소개", 0L, null, "", 0L, "", 7);
    service.update(SELLER, seven);
    verify(store)
        .upsert(
            eq(SELLER), org.mockito.ArgumentMatchers.argThat(v -> v.dispatchDeadlineDays() == 7));

    assertThatThrownBy(
            () -> service.update(SELLER, new StoreSettingsDraft("x", 0L, null, "", 0L, "", 0)))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(
            () -> service.update(SELLER, new StoreSettingsDraft("x", 0L, null, "", 0L, "", 8)))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void rejectsOutOfRangeMoneyAndBadPhone() {
    assertThatThrownBy(() -> service.update(SELLER, draft("x", -1L, null, "")))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.update(SELLER, draft("x", 100_001L, null, "")))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.update(SELLER, draft("x", 0L, 0L, "")))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.update(SELLER, draft("x", 0L, null, "02-123-4567")))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void thresholdAndPhoneHelpersNormalize() {
    assertThat(StoreSettingsService.threshold(null)).isNull();
    assertThat(StoreSettingsService.threshold(50_000L)).isEqualTo(50_000L);
    assertThat(StoreSettingsService.phone(" 010 8765-4321 ")).isEqualTo("01087654321");
    assertThat(StoreSettingsService.phone(null)).isEmpty();
  }

  @Test
  void quoteUsesStoredSettingsAndFreeThreshold() {
    StoreSettingsView settings =
        new StoreSettingsView("", "", 3_000L, 50_000L, "", 0L, "", 2, null);
    when(store.find(SELLER)).thenReturn(Optional.of(settings));

    assertThat(service.quote(SELLER, 49_999L)).isEqualTo(new ShippingQuote(3_000L, 50_000L));
    assertThat(service.quote(SELLER, 50_000L)).isEqualTo(new ShippingQuote(0L, 50_000L));
  }

  @Test
  void sellerWithoutSettingsQuotesNoFeeAndNoThreshold() {
    when(store.find(SELLER)).thenReturn(Optional.empty());

    assertThat(service.quote(SELLER, 1_000L)).isEqualTo(new ShippingQuote(0L, null));
  }

  @Test
  void groupPaysItsHighestProductFeeAndKeepsTheStoreThreshold() {
    StoreSettingsView settings =
        new StoreSettingsView("", "", 3_000L, 50_000L, "", 0L, "", 2, null);
    java.util.UUID own = java.util.UUID.randomUUID();
    java.util.UUID other = java.util.UUID.randomUUID();
    when(store.find(SELLER)).thenReturn(Optional.of(settings));
    when(store.productFees(SELLER, java.util.List.of(own, other)))
        .thenReturn(java.util.Arrays.asList(5_000L, null));

    assertThat(service.quote(SELLER, 20_000L, java.util.List.of(own, other)))
        .isEqualTo(new ShippingQuote(5_000L, 50_000L));
    assertThat(service.quote(SELLER, 50_000L, java.util.List.of(own, other)))
        .isEqualTo(new ShippingQuote(0L, 50_000L));
  }
}
