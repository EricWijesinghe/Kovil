package com.kovil.seller.internal;

import com.kovil.media.api.OpenSellerApplicationQuery;
import org.springframework.stereotype.Component;

/** Answers the media module's document-upload gate from the seller application table. */
@Component
class OpenSellerApplications implements OpenSellerApplicationQuery {

  private final SellerRepository repo;

  OpenSellerApplications(SellerRepository repo) {
    this.repo = repo;
  }

  @Override
  public boolean hasOpenApplication(long userId) {
    return DocumentUploadGate.accepts(repo, userId);
  }
}
