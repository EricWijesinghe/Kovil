package com.kovil.telecom.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.telecom.api.TelecomDtos.Applicant;
import com.kovil.telecom.api.TelecomDtos.ArcStatus;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EligibilityTest {

  private static ListingRow listing(String visas, int minStay, boolean arc) {
    return new ListingRow(
        UUID.randomUUID(),
        UUID.randomUUID(),
        "HIREVISA",
        "HireVisa SIM",
        "SKU-1",
        "USIM",
        "t",
        null,
        30,
        0L,
        60,
        visas,
        minStay,
        arc,
        0L,
        1L,
        true,
        true);
  }

  @Test
  void eligibleWhenAllAnswersMeetTheRules() {
    ListingRow row = listing("D-2,E-7", 30, true);
    assertThat(Eligibility.reasons(row, new Applicant("E-7", 60, ArcStatus.HOLDER))).isEmpty();
  }

  @Test
  void reportsEveryFailedRule() {
    ListingRow row = listing("D-2", 30, true);
    List<String> reasons = Eligibility.reasons(row, new Applicant("F-2", 10, ArcStatus.APPLYING));
    assertThat(reasons)
        .containsExactly(
            Eligibility.VISA_TYPE, Eligibility.STAY_TOO_SHORT, Eligibility.ARC_REQUIRED);
  }

  @Test
  void nullVisaListAcceptsAnyVisa() {
    ListingRow row = listing(null, 0, false);
    assertThat(Eligibility.reasons(row, new Applicant("X-9", 0, ArcStatus.NONE))).isEmpty();
  }
}
