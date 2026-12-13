package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.api.TrackingAnomalyType;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TrackingAnomalyTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

  private static TrackingFacts facts(
      OrderState status,
      Instant paidAt,
      Instant shippedAt,
      String tracking,
      String shipment,
      boolean collected,
      int uses) {
    return new TrackingFacts(
        UUID.randomUUID(),
        "KV-1",
        7L,
        status,
        paidAt,
        shippedAt,
        tracking,
        shipment,
        collected,
        uses,
        UUID.randomUUID(),
        false);
  }

  private static TrackingFacts shipped(Instant shippedAt, String shipment, boolean collected) {
    return facts(
        OrderState.SHIPPED,
        NOW.minus(Duration.ofDays(5)),
        shippedAt,
        "CJ123456",
        shipment,
        collected,
        1);
  }

  @Test
  void missingEntryDeadlineIsTwoBusinessDaysAtTheSameKstTime() {
    Instant thursdayTenKst = Instant.parse("2026-12-03T01:00:00Z");
    Instant mondayTenKst = Instant.parse("2026-12-07T01:00:00Z");

    assertThat(TrackingAnomaly.dispatchDeadline(thursdayTenKst)).isEqualTo(mondayTenKst);
  }

  @Test
  void missingEntryFlagsPaidOrderAtBusinessDeadlineBoundary() {
    Instant paid = Instant.parse("2026-12-03T01:00:00Z");
    Instant deadline = Instant.parse("2026-12-07T01:00:00Z");
    TrackingFacts unentered = facts(OrderState.PAID, paid, null, null, null, false, 0);

    assertThat(TrackingAnomaly.classify(unentered, deadline))
        .containsExactly(TrackingAnomalyType.MISSING_ENTRY);
    assertThat(TrackingAnomaly.classify(unentered, deadline.minusSeconds(1))).isEmpty();
  }

  @Test
  void missingEntryIgnoresOrderWithTrackingNumber() {
    TrackingFacts entered =
        facts(
            OrderState.PREPARING, NOW.minus(Duration.ofDays(9)), null, "CJ123456", null, false, 1);

    assertThat(TrackingAnomaly.classify(entered, NOW))
        .doesNotContain(TrackingAnomalyType.MISSING_ENTRY);
  }

  @Test
  void notCollectedFlagsAtExactly48Hours() {
    Instant entered = NOW.minus(Duration.ofHours(48));

    assertThat(TrackingAnomaly.classify(shipped(entered, "REGISTERED", false), NOW))
        .containsExactly(TrackingAnomalyType.NOT_COLLECTED_48H);
  }

  @Test
  void notCollectedIgnoresOneSecondShy() {
    Instant entered = NOW.minus(Duration.ofHours(48)).plusSeconds(1);

    assertThat(TrackingAnomaly.classify(shipped(entered, "REGISTERED", false), NOW)).isEmpty();
  }

  @Test
  void notCollectedIgnoredWhenCarrierCollected() {
    Instant entered = NOW.minus(Duration.ofDays(3));

    assertThat(TrackingAnomaly.classify(shipped(entered, "IN_TRANSIT", true), NOW)).isEmpty();
  }

  @Test
  void deliveredWithoutCollectionFlagsDeliveredShipmentWithoutPickup() {
    TrackingFacts delivered = shipped(NOW.minus(Duration.ofHours(1)), "DELIVERED", false);

    assertThat(TrackingAnomaly.classify(delivered, NOW))
        .containsExactly(TrackingAnomalyType.DELIVERED_NO_COLLECTION);
  }

  @Test
  void releasedDeliveredWithoutCollectionIsClean() {
    TrackingFacts f = shipped(NOW.minus(Duration.ofHours(1)), "DELIVERED", false);
    TrackingFacts released =
        new TrackingFacts(
            f.sellerOrderId(),
            f.orderNo(),
            f.sellerId(),
            f.status(),
            f.paidAt(),
            f.shippedAt(),
            f.trackingNo(),
            f.shipmentStatus(),
            false,
            1,
            f.sellerPublicId(),
            true);

    assertThat(TrackingAnomaly.classify(released, NOW)).isEmpty();
  }

  @Test
  void deliveredWithCollectionIsClean() {
    TrackingFacts delivered = shipped(NOW.minus(Duration.ofDays(4)), "DELIVERED", true);

    assertThat(TrackingAnomaly.classify(delivered, NOW)).isEmpty();
  }

  @Test
  void duplicateTrackingFlagsSharedNumber() {
    TrackingFacts shared = facts(OrderState.SHIPPED, NOW, NOW, "CJ123456", "REGISTERED", false, 2);

    assertThat(TrackingAnomaly.classify(shared, NOW))
        .containsExactly(TrackingAnomalyType.DUPLICATE_TRACKING);
  }

  @Test
  void cleanOrderHasNoAnomalies() {
    TrackingFacts clean = facts(OrderState.SHIPPED, NOW, NOW, "CJ123456", "IN_TRANSIT", true, 1);

    assertThat(TrackingAnomaly.classify(clean, NOW)).isEmpty();
  }

  @Test
  void classifyReturnsEveryMatchingCategoryInEnumOrder() {
    TrackingFacts both =
        facts(
            OrderState.SHIPPED,
            NOW.minus(Duration.ofDays(9)),
            NOW.minus(Duration.ofDays(3)),
            "CJ123456",
            "REGISTERED",
            false,
            2);

    List<TrackingAnomalyType> found = TrackingAnomaly.classify(both, NOW);

    assertThat(found)
        .containsExactly(
            TrackingAnomalyType.NOT_COLLECTED_48H, TrackingAnomalyType.DUPLICATE_TRACKING);
  }
}
