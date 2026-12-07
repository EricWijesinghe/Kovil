package com.kovil.integration.juso.internal;

/** One juso result row, already reduced to the fields the address module uses. */
record JusoAddress(String roadAddress, String jibunAddress, String zipCode, String admCode) {}
