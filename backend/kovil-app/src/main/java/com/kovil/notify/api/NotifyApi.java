package com.kovil.notify.api;

import java.util.Map;

/** Public entry point for other modules. Enqueues only; delivery happens asynchronously. */
public interface NotifyApi {

  /** Returns false when suppressed, e.g. MARKETING without active consent. */
  boolean enqueue(
      long userId, NotifyCategory category, TemplateKey key, Map<String, String> variables);
}
