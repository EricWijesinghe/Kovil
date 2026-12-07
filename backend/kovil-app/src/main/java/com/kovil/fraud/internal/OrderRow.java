package com.kovil.fraud.internal;

import java.util.UUID;

/** Order-side facts read from the database before scoring. */
record OrderRow(
    UUID orderId,
    long buyerId,
    long totalKrw,
    long accountAgeDays,
    long ordersLastHour,
    long couponUses30d) {}
