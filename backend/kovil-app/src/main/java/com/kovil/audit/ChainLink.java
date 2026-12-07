package com.kovil.audit;

/**
 * One stored row as the verifier sees it. {@code recomputedHash} is audit_row_hash() over its
 * current values.
 */
public record ChainLink(long seq, String prevHash, String rowHash, String recomputedHash) {}
