package com.kovil.media.api;

/**
 * Lets media ask whether a customer may upload seller documents. Declared here, in the consumer,
 * and implemented by the seller module, so media does not depend on seller and no cycle forms.
 */
@FunctionalInterface
public interface OpenSellerApplicationQuery {

  /**
   * True when the user has a seller application in REQUESTED or VERIFYING, or the latest one was
   * REJECTED with a document still rejected (the applicant re-uploads it before reapplying).
   */
  boolean hasOpenApplication(long userId);
}
