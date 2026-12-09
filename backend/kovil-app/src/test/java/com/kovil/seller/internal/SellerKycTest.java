package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.seller.api.SellerDtos.KycSummary;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SellerKycTest {

  @Test
  void maskShowsOnlyLastThreeCharacters() {
    assertThat(SellerKyc.maskTail("1248100998")).isEqualTo("*******998");
    assertThat(SellerKyc.maskTail("12")).isEqualTo("12");
    assertThat(SellerKyc.maskTail(null)).isNull();
  }

  @Test
  void documentStatusFollowsApplicationState() {
    assertThat(SellerKyc.bizDocStatus(SellerApplicationStatus.REQUESTED))
        .isEqualTo("PENDING_REVIEW");
    assertThat(SellerKyc.bizDocStatus(SellerApplicationStatus.VERIFYING))
        .isEqualTo("PENDING_REVIEW");
    assertThat(SellerKyc.bizDocStatus(SellerApplicationStatus.APPROVED)).isEqualTo("VERIFIED");
    assertThat(SellerKyc.bizDocStatus(SellerApplicationStatus.REJECTED)).isEqualTo("REJECTED");
  }

  @Test
  void ekycMapsEveryKycStatus() {
    assertThat(SellerKyc.ekycStatus("NONE")).isEqualTo("NOT_STARTED");
    assertThat(SellerKyc.ekycStatus("L1")).isEqualTo("NOT_STARTED");
    assertThat(SellerKyc.ekycStatus("PENDING_L2")).isEqualTo("PENDING");
    assertThat(SellerKyc.ekycStatus("L2_APPROVED")).isEqualTo("APPROVED");
    assertThat(SellerKyc.ekycStatus("L2_REJECTED")).isEqualTo("REJECTED");
  }

  @Test
  void summaryMasksRegNoAndMarksSalesRegAbsent() {
    KycSummary s = SellerKyc.summary("L1", "L1", "VERIFIED", "1248100998", null);

    assertThat(s.level()).isEqualTo("L1");
    assertThat(s.bizRegNoMasked()).isEqualTo("*******998");
    assertThat(s.salesRegNo()).isNull();
    assertThat(s.documents())
        .extracting(d -> d.type() + "=" + d.status())
        .containsExactly("BUSINESS_REG=VERIFIED", "SALES_REG=NOT_PROVIDED", "EKYC_L2=NOT_STARTED");
  }

  @Test
  void summarySubmittedSalesRegWhenPresent() {
    KycSummary s =
        SellerKyc.summary("L0", "NONE", "PENDING_REVIEW", "1248100998", "2026-SEOUL-0001");

    assertThat(s.salesRegNo()).isEqualTo("************001");
    assertThat(s.documents().get(1).status()).isEqualTo("SUBMITTED");
  }

  @Test
  void previewUrlAttachesOnlyToAnUploadedDocument() {
    KycSummary s =
        SellerKyc.summary(
            "L0",
            "NONE",
            "PENDING_REVIEW",
            "1248100998",
            "2026-SEOUL-0001",
            Map.of("BUSINESS_REG", "https://signed.example/biz"));

    assertThat(s.documents().get(0).previewUrl()).isEqualTo("https://signed.example/biz");
    assertThat(s.documents().get(1).previewUrl()).isNull();
    assertThat(s.documents().get(2).previewUrl()).isNull();
  }
}
