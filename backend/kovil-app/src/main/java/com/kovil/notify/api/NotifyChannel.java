package com.kovil.notify.api;

/**
 * Delivery channels. SMS is a fallback, never the first choice for ads (ADR-034 rev.1). ALIMTALK is
 * informational only (Kakao rule: no ads), so it never appears in the marketing chain.
 */
public enum NotifyChannel {
  PUSH,
  ALIMTALK,
  SMS,
  EMAIL
}
