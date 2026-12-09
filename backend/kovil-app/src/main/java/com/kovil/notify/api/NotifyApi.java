package com.kovil.notify.api;

import java.util.Map;

/** Public entry point for other modules. Enqueues only; delivery happens asynchronously. */
public interface NotifyApi {

  /** Returns false when suppressed, e.g. MARKETING without active consent. */
  boolean enqueue(
      long userId, NotifyCategory category, TemplateKey key, Map<String, String> variables);

  /**
   * Like enqueue, but at most once per (template, user, dedupeKey): a replay inserts nothing and
   * posts nothing. Used for scheduled reminders that a scan may find more than once.
   */
  boolean enqueueOnce(
      long userId,
      NotifyCategory category,
      TemplateKey key,
      Map<String, String> variables,
      String dedupeKey);
}
