package com.kovil.fraud.internal;

import java.time.LocalDate;

/** Aggregate-only day snapshot. No buyer, order, or device identifiers. */
record KpiSnapshot(
    LocalDate day,
    long placed,
    long paid,
    long cancelled,
    long paidGmvKrw,
    long assessed,
    long reviewRequired,
    long blocked,
    long openReviews) {

  String toPrompt() {
    return "Daily ops brief for "
        + day
        + ". Orders placed "
        + placed
        + ", paid "
        + paid
        + ", cancelled "
        + cancelled
        + ", paid GMV KRW "
        + paidGmvKrw
        + ". Fraud assessed "
        + assessed
        + ", review "
        + reviewRequired
        + ", blocked "
        + blocked
        + ", open review items "
        + openReviews
        + ". Summarize in 3 short sentences for the owner.";
  }
}
