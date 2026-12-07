package com.kovil.shared.web;

/** Page size rule from the contract: default 20, clamped to 1..100. */
public final class Limit {

  public static final int DEFAULT = 20;
  public static final int MIN = 1;
  public static final int MAX = 100;

  private Limit() {}

  public static int clamp(Integer requested) {
    return requested == null ? DEFAULT : Math.clamp(requested.longValue(), MIN, MAX);
  }
}
