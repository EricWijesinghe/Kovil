package com.kovil.cart.api;

/** A cart line as checkout reads it: internal SKU id and requested quantity. */
public record CartLine(long skuId, int qty) {}
