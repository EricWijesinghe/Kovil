package com.kovil.system.fx;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One display rate. krwPerUnit is KRW per one unit of the currency. asOf is the market date of a
 * feed rate; null for an admin fallback rate, which carries no date.
 */
public record FxQuote(String currency, BigDecimal krwPerUnit, LocalDate asOf, String source) {}
