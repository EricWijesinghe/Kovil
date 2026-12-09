package com.kovil.privacy.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.privacy.api.DeletionBlockersView;
import com.kovil.shared.web.ApiException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class DeletionServiceTest {

  private final SubjectRepository subjects = mock(SubjectRepository.class);
  private final DeletionBlockerRepository blockers = mock(DeletionBlockerRepository.class);
  private final Clock clock = Clock.fixed(Instant.parse("2026-12-09T00:00:00Z"), ZoneOffset.UTC);
  private final DeletionService service =
      new DeletionService(subjects, mock(RetentionRuleRepository.class), blockers, clock);

  @Test
  void openOrderBlocksDeletionAndNothingIsMarked() {
    when(blockers.load(7L)).thenReturn(DeletionBlockersView.of(1, 0, 0, 0));

    assertThatThrownBy(() -> service.request(7L, null))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT));
    verify(subjects, never()).markDeleted(anyLong(), any(), any(), any());
  }

  @Test
  void openClaimBlocksDeletion() {
    when(blockers.load(7L)).thenReturn(DeletionBlockersView.of(0, 2, 500, 3));

    assertThatThrownBy(() -> service.request(7L, null)).isInstanceOf(ApiException.class);
  }

  @Test
  void pointsAndCouponsAloneDoNotBlock() {
    assertThat(DeletionBlockersView.of(0, 0, 1200, 4).blocked()).isFalse();
  }
}
