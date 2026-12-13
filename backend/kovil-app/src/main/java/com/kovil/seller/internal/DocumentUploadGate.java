package com.kovil.seller.internal;

/**
 * Who may upload onboarding documents: an applicant with an open application, or one whose latest
 * application was rejected and who still has a rejected document to replace (S-02: fix it, then
 * reapply). A whole-application rejection alone does not reopen uploads.
 */
final class DocumentUploadGate {

  private DocumentUploadGate() {}

  static boolean accepts(SellerRepository repo, long userId) {
    if (repo.findOpenByUser(userId).isPresent()) {
      return true;
    }
    boolean latestRejected =
        repo.findLatestByUser(userId)
            .map(latest -> latest.status() == SellerApplicationStatus.REJECTED)
            .orElse(false);
    return latestRejected && repo.hasRejectedDocument(userId);
  }
}
