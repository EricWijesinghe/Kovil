package com.kovil.shared.web;

/** Stable machine-readable error codes (RFC 9457 `code` extension). Clients branch on these. */
public final class ErrorCode {

  public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
  public static final String AUTH_REQUIRED = "AUTH_REQUIRED";
  public static final String AUTH_FORBIDDEN = "AUTH_FORBIDDEN";
  public static final String INVALID_CREDENTIALS = "INVALID_CREDENTIALS";
  public static final String ACCOUNT_LOCKED = "ACCOUNT_LOCKED";
  public static final String EMAIL_TAKEN = "EMAIL_TAKEN";

  /** Existing account signed up with Kakao; the client offers that login instead. */
  public static final String EMAIL_TAKEN_KAKAO = "EMAIL_TAKEN_KAKAO";

  /** Existing account signed up with an email code; the client offers that login instead. */
  public static final String EMAIL_TAKEN_EMAIL_CODE = "EMAIL_TAKEN_EMAIL_CODE";

  public static final String EMAIL_LINK_INVALID = "EMAIL_LINK_INVALID";
  public static final String AGE_RESTRICTED = "AGE_RESTRICTED";
  public static final String CONSENT_REQUIRED = "CONSENT_REQUIRED";
  public static final String OTP_INVALID = "OTP_INVALID";
  public static final String OTP_LOCKED = "OTP_LOCKED";
  public static final String REFRESH_INVALID = "REFRESH_INVALID";
  public static final String TURNSTILE_FAILED = "TURNSTILE_FAILED";
  public static final String PASSWORD_BREACHED = "PASSWORD_BREACHED";
  public static final String PASSWORD_WEAK = "PASSWORD_WEAK";
  public static final String RATE_LIMITED = "RATE_LIMITED";
  public static final String SERVICE_UNAVAILABLE = "SERVICE_UNAVAILABLE";
  public static final String NOT_FOUND = "NOT_FOUND";

  /** Too many unpaid orders open at once; pay or wait for the 15-minute holds to lapse. */
  public static final String UNPAID_ORDER_LIMIT = "UNPAID_ORDER_LIMIT";

  public static final String NOT_IMPLEMENTED = "NOT_IMPLEMENTED";
  public static final String FEATURE_DISABLED = "FEATURE_DISABLED";
  public static final String PASSKEY_INVALID = "PASSKEY_INVALID";
  public static final String ORDER_STATE_CONFLICT = "ORDER_STATE_CONFLICT";
  public static final String WITHDRAWAL_BLOCKED = "WITHDRAWAL_BLOCKED";
  public static final String WITHDRAWAL_ALREADY_REQUESTED = "WITHDRAWAL_ALREADY_REQUESTED";
  public static final String WITHDRAWAL_NOT_REQUESTED = "WITHDRAWAL_NOT_REQUESTED";
  public static final String SKU_UNAVAILABLE = "SKU_UNAVAILABLE";

  /**
   * Resume re-check: the amount no longer matches the unpaid order, so it must be checked out
   * again.
   */
  public static final String PRICE_CHANGED = "PRICE_CHANGED";

  public static final String CART_EMPTY = "CART_EMPTY";
  public static final String COUPON_INVALID = "COUPON_INVALID";
  public static final String COUPON_NOT_APPLICABLE = "COUPON_NOT_APPLICABLE";
  public static final String COUPON_CODE_TAKEN = "COUPON_CODE_TAKEN";
  public static final String TIME_DEAL_UNAVAILABLE = "TIME_DEAL_UNAVAILABLE";
  public static final String TIME_DEAL_LIMIT_EXCEEDED = "TIME_DEAL_LIMIT_EXCEEDED";
  public static final String TIME_DEAL_CLOSED = "TIME_DEAL_CLOSED";
  public static final String PERIOD_DISCOUNT_OVERLAP = "PERIOD_DISCOUNT_OVERLAP";

  /** Waybill names a carrier outside the supported list (GET /v1/seller/carriers). */
  public static final String CARRIER_UNSUPPORTED = "CARRIER_UNSUPPORTED";

  /** Tracking number already used for another buyer or address (combined packing only). */
  public static final String TRACKING_NO_IN_USE = "TRACKING_NO_IN_USE";

  /** The carrier's tracking has no such waybill; nothing ships until the number is fixed. */
  public static final String TRACKING_NOT_FOUND = "TRACKING_NOT_FOUND";

  /** The carrier tracking lookup failed; the seller retries later. */
  public static final String TRACKING_LOOKUP_UNAVAILABLE = "TRACKING_LOOKUP_UNAVAILABLE";

  public static final String IDEMPOTENCY_KEY_REUSED = "IDEMPOTENCY_KEY_REUSED";
  public static final String IDEMPOTENCY_IN_PROGRESS = "IDEMPOTENCY_IN_PROGRESS";

  private ErrorCode() {}
}
