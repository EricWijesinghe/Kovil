package com.kovil.seller.internal;

import com.kovil.seller.api.SellerDtos.Address;
import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.user.api.TestSellerAccountSeeded;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Turns the stg test seller login into an approved seller through the normal apply and approve path
 * (profile, SELLER role, events), once. Only the stg-only seeder publishes the event.
 */
@Component
class TestSellerSeedListener {

  /** Synthetic 사업자등록번호 with a valid NTS check digit (999 is not an issuing tax office). */
  static final String TEST_REG_NO = "9999900005";

  static final ApplicationDraft DRAFT =
      new ApplicationDraft(
          "INDIVIDUAL",
          "코빌 테스트 스토어",
          TEST_REG_NO,
          null,
          "테스트 대표",
          "test-seller@kovil.invalid",
          new Address("서울특별시 중구 세종대로 110", "테스트", "04524"));

  private final SellerService sellers;
  private final SellerRepository repo;

  TestSellerSeedListener(SellerService sellers, SellerRepository repo) {
    this.sellers = sellers;
    this.repo = repo;
  }

  @EventListener
  void onSeeded(TestSellerAccountSeeded event) {
    long userId = event.sellerUserId();
    if (repo.profileExistsForUser(userId)) {
      return;
    }
    UUID applicationId =
        repo.findOpenByUser(userId)
            .map(ApplicationRow::publicId)
            .orElseGet(() -> sellers.apply(userId, DRAFT).id());
    sellers.approve(applicationId, event.reviewerUserId());
  }
}
