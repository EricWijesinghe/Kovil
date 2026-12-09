package com.kovil.survey.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.promo.api.PromoApi;
import com.kovil.shared.web.ApiException;
import com.kovil.survey.api.SurveyDtos.StyleSurveyRequest;
import com.kovil.survey.api.SurveyDtos.StyleSurveyView;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SurveyServiceTest {

  private static final StyleSurveyRequest REQUEST =
      new StyleSurveyRequest(List.of("minimal", "lovely"), null, null, null, null, null);

  @Test
  void firstCompletionIssuesCouponOnce() {
    SurveyRepository repo = mock(SurveyRepository.class);
    PromoApi promo = mock(PromoApi.class);
    when(repo.upsert(eq(7L), any())).thenReturn(true);

    var result = new SurveyService(repo, promo).submit(7L, REQUEST);

    assertThat(result.couponIssued()).isTrue();
    verify(promo, times(1)).issueStyleSurveyCoupon(7L);
  }

  @Test
  void resubmitUpdatesAnswersWithoutCouponIssuance() {
    SurveyRepository repo = mock(SurveyRepository.class);
    PromoApi promo = mock(PromoApi.class);
    when(repo.upsert(eq(7L), any())).thenReturn(false);

    var result = new SurveyService(repo, promo).submit(7L, REQUEST);

    assertThat(result.couponIssued()).isFalse();
    verify(promo, never()).issueStyleSurveyCoupon(anyLong());
  }

  @Test
  void invalidSubmitNeverTouchesStorageOrPromo() {
    SurveyRepository repo = mock(SurveyRepository.class);
    PromoApi promo = mock(PromoApi.class);
    var invalid = new StyleSurveyRequest(List.of("minimal"), null, null, null, null, null);

    assertThatThrownBy(() -> new SurveyService(repo, promo).submit(7L, invalid))
        .isInstanceOf(ApiException.class);
    verify(repo, never()).upsert(anyLong(), any());
    verify(promo, never()).issueStyleSurveyCoupon(anyLong());
  }

  @Test
  void statusReportsIncompleteWhenNoRow() {
    SurveyRepository repo = mock(SurveyRepository.class);
    when(repo.find(7L)).thenReturn(Optional.empty());

    var status = new SurveyService(repo, mock(PromoApi.class)).status(7L);

    assertThat(status.completed()).isFalse();
    assertThat(status.answers()).isNull();
  }

  @Test
  void skipRecordsSkipAndStatusReportsSkipped() {
    SurveyRepository repo = mock(SurveyRepository.class);
    when(repo.isSkipped(7L)).thenReturn(true);
    when(repo.find(7L)).thenReturn(Optional.empty());
    var service = new SurveyService(repo, mock(PromoApi.class));

    service.skip(7L);
    var status = service.status(7L);

    verify(repo).recordSkip(7L);
    assertThat(status.completed()).isFalse();
    assertThat(status.skipped()).isTrue();
  }

  @Test
  void skipDoesNotBlockLaterCompletion() {
    SurveyRepository repo = mock(SurveyRepository.class);
    PromoApi promo = mock(PromoApi.class);
    when(repo.isSkipped(7L)).thenReturn(true);
    when(repo.find(7L))
        .thenReturn(
            Optional.of(
                new StyleSurveyView(
                    List.of("minimal", "lovely"), List.of(), null, null, null, null)));
    when(repo.upsert(eq(7L), any())).thenReturn(true);
    var service = new SurveyService(repo, promo);

    service.submit(7L, REQUEST);
    var status = service.status(7L);

    assertThat(status.completed()).isTrue();
    verify(promo, times(1)).issueStyleSurveyCoupon(7L);
  }

  @Test
  void statusReturnsStoredAnswers() {
    SurveyRepository repo = mock(SurveyRepository.class);
    var stored =
        new StyleSurveyView(List.of("street", "casual"), List.of(), null, null, null, null);
    when(repo.find(7L)).thenReturn(Optional.of(stored));

    var status = new SurveyService(repo, mock(PromoApi.class)).status(7L);

    assertThat(status.completed()).isTrue();
    assertThat(status.answers()).isEqualTo(stored);
  }
}
