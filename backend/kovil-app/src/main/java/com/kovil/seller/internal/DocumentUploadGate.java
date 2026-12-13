package com.kovil.seller.internal;

/**
 * Who may upload onboarding documents: an applicant with an open application, or one whose latest
 * application was rejected (S-02: fix the rejected document, then reapply).
 */
final class DocumentUploadGate {

  private DocumentUploadGate() {}

  static boolean accepts(SellerRepository repo, long userId) {
    if (repo.findOpenByUser(userId).isPresent()) {
      return true;
    }
    return repo.findLatestByUser(userId)
        .map(latest -> latest.status() == SellerApplicationStatus.REJECTED)
        .orElse(false);
  }
}
