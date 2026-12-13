package com.kovil.system.fx;

import java.time.LocalDate;

/** A stored feed rate: rateMicro is KRW per unit times 1,000,000 (no floating point money). */
public record FxFeedRow(String currency, long rateMicro, LocalDate asOf) {}
