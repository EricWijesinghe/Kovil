package com.kovil.shipping.api;

/** One supported carrier for the waybill picker; {@code code} is what a ship request sends. */
public record CarrierOption(String code, String labelKo, String labelEn) {}
