package com.kovil.review.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;

/** Review-module failures as shared ApiException (rendered as RFC 9457 by the shared handler). */
final class ReviewErrors {

  static final String NOT_ELIGIBLE = "REVIEW_NOT_ELIGIBLE";
  static final String ALREADY_REVIEWED = "REVIEW_ALREADY_EXISTS";
  static final String OWN_CONTENT = "REVIEW_OWN_CONTENT";
  static final String ALREADY_REPORTED = "REPORT_ALREADY_EXISTS";
  static final String REPORT_RESOLVED = "REPORT_ALREADY_RESOLVED";
  static final String NOT_APPEALABLE = "REVIEW_NOT_APPEALABLE";
  static final String ALREADY_APPEALED = "REVIEW_ALREADY_APPEALED";

  private ReviewErrors() {}

  /** Same answer for "missing" and "not yours", so ids cannot be probed. */
  static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Review not found");
  }

  static ApiException productNotFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Product not found");
  }

  static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }

  static ApiException notEligible() {
    return new ApiException(
        HttpStatus.FORBIDDEN,
        NOT_ELIGIBLE,
        "Only buyers of a delivered order can review this product");
  }

  static ApiException alreadyReviewed() {
    return new ApiException(
        HttpStatus.CONFLICT, ALREADY_REVIEWED, "You have already reviewed this product");
  }

  static ApiException ownContent() {
    return new ApiException(
        HttpStatus.CONFLICT, OWN_CONTENT, "You cannot vote on or report your own review");
  }

  static ApiException alreadyReported() {
    return new ApiException(
        HttpStatus.CONFLICT, ALREADY_REPORTED, "You have already reported this review");
  }

  static ApiException reportResolved() {
    return new ApiException(
        HttpStatus.CONFLICT, REPORT_RESOLVED, "This report is already resolved");
  }

  static ApiException notAppealable() {
    return new ApiException(
        HttpStatus.CONFLICT, NOT_APPEALABLE, "Only a review under a report hold can be appealed");
  }

  static ApiException alreadyAppealed() {
    return new ApiException(
        HttpStatus.CONFLICT, ALREADY_APPEALED, "This review already has an appeal");
  }
}
