package com.kovil.settlement.internal;

import java.util.UUID;

/** Snapshot of the active take rate; stored on each seller_settlement row. */
record FeePolicy(UUID id, int rateBp, int pgPassThroughBp) {}
