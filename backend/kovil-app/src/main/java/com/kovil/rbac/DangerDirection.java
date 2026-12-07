package com.kovil.rbac;

/**
 * Which move of a numeric setting is the dangerous one. NONE means direction never gates a write.
 */
public enum DangerDirection {
  UP,
  DOWN,
  NONE
}
