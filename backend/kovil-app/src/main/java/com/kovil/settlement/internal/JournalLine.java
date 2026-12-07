package com.kovil.settlement.internal;

/**
 * One signed leg of a journal: positive is a debit, negative a credit. Zero legs are dropped on
 * post.
 */
record JournalLine(String account, long amountKrw) {}
