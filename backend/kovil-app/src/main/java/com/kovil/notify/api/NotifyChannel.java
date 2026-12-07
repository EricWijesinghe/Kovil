package com.kovil.notify.api;

/** Delivery channels. SMS is a fallback, never the first choice for ads (ADR-034 rev.1). */
public enum NotifyChannel {
  PUSH,
  SMS,
  EMAIL
}
