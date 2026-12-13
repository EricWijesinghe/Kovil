package com.kovil.seller.api;

/** Where and at what fee a seller takes returned items back (store settings, S-05). */
public record SellerReturnTerms(String returnAddress, long returnFeeKrw) {}
