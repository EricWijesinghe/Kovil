package com.kovil.timedeal.internal;

/** An item whose deal is live now and whose buyer still has per-user quota. */
record ActiveItem(long itemId, long skuId, long dealPriceKrw, int perUserLimit) {}
