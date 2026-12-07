package com.kovil.notify.api;

/** Other modules post in-app messages here (Q&A answers, deals, followed-shop arrivals). */
public interface InboxApi {

  /** Returns false when suppressed, e.g. a MARKETING kind without active consent. */
  boolean post(InboxPost post);
}
