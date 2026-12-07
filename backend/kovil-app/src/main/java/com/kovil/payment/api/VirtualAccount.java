package com.kovil.payment.api;

import java.time.Instant;

/** Issued virtual account for a VBANK payment. The deposit must arrive before {@code dueAt}. */
public record VirtualAccount(String bankCode, String accountNumber, Instant dueAt) {}
