package com.kovil.payment.api;

import java.util.UUID;

/** Params for the Toss SDK requestPayment (openapi TossClientParams). Public values only. */
public record TossCheckoutParams(
    String clientKey,
    UUID orderId,
    long amount,
    String orderName,
    String successUrl,
    String failUrl,
    String customerKey) {}
