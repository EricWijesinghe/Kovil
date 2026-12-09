package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.returns.api.ReturnReason;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReturnPolicyTest {

  private static final Instant DELIVERED = Instant.parse("2027-03-01T03:00:00Z");

  @Test
  void windowIsOpenUpToSevenDaysAfterDelivery() {
    ReturnPolicy.requireEligible(line("DELIVERED", DELIVERED), DELIVERED.plus(Duration.ofDays(7)));
  }

  @Test
  void windowClosesAfterSevenDays() {
    Instant late = DELIVERED.plus(Duration.ofDays(7)).plusSeconds(1);

    assertThatThrownBy(() -> ReturnPolicy.requireEligible(line("DELIVERED", DELIVERED), late))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.code()).isEqualTo(ReturnErrors.WINDOW_CLOSED));
  }

  @Test
  void undeliveredLineIsNotEligible() {
    assertThatThrownBy(() -> ReturnPolicy.requireEligible(line("SHIPPED", null), DELIVERED))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.code()).isEqualTo(ReturnErrors.NOT_ELIGIBLE));
  }

  @Test
  void photoIdsAreCappedDistinctAndNeverNull() {
    UUID one = UUID.randomUUID();
    assertThat(ReturnPolicy.validPhotos(null)).isEmpty();
    assertThat(ReturnPolicy.validPhotos(List.of(one))).containsExactly(one);
    assertThatThrownBy(() -> ReturnPolicy.validPhotos(List.of(one, one)))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
    assertThatThrownBy(() -> ReturnPolicy.validPhotos(Arrays.asList(one, null)))
        .isInstanceOf(ApiException.class);
    List<UUID> six =
        List.of(
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID());
    assertThatThrownBy(() -> ReturnPolicy.validPhotos(six))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
  }

  private static ReturnLine line(String sellerStatus, Instant deliveredAt) {
    return new ReturnLine(
        UUID.randomUUID(),
        UUID.randomUUID(),
        UUID.randomUUID(),
        1L,
        sellerStatus,
        deliveredAt,
        1L,
        1L,
        10_000L,
        1);
  }

  @Test
  void defectiveAndWrongItemClaimsNeedAPhoto() {
    assertThatThrownBy(() -> ReturnPolicy.requirePhotosFor(ReturnReason.DEFECTIVE, List.of()))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
    assertThatThrownBy(() -> ReturnPolicy.requirePhotosFor(ReturnReason.WRONG_ITEM, null))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void changeOfMindAndSizeReasonsDoNotNeedAPhoto() {
    ReturnPolicy.requirePhotosFor(ReturnReason.CHANGED_MIND, List.of());
    ReturnPolicy.requirePhotosFor(ReturnReason.SIZE_MISMATCH, List.of());
    ReturnPolicy.requirePhotosFor(ReturnReason.DEFECTIVE, List.of(UUID.randomUUID()));
  }
}
