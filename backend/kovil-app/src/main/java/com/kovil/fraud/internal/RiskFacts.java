package com.kovil.fraud.internal;

/** Inputs to the rule score. Counts are per buyer or per device/IP, computed by the repository. */
record RiskFacts(
    long orderTotalKrw,
    long accountAgeDays,
    long ordersLastHour,
    long deviceBuyers,
    long ipBuyers,
    boolean geoMismatch,
    long couponUses30d) {}
