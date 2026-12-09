package com.kovil.benefits.api;

/**
 * This month's (Seoul) benefit cost next to commission revenue, plus translation cost. Amounts in
 * KRW.
 */
public record BenefitsSummary(
    String month,
    long couponCostKrw,
    long pointsCostKrw,
    long commissionRevenueKrw,
    long translatedChars,
    long translationUnitPriceKrwPer1k,
    long translationCostKrw) {}
