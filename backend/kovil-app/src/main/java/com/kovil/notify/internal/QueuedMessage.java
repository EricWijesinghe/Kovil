package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.TemplateKey;
import java.util.Map;
import java.util.UUID;

/** One row of {@code notify_message} as the dispatcher sees it. */
record QueuedMessage(
    UUID id,
    long userId,
    NotifyCategory category,
    TemplateKey templateKey,
    String locale,
    Map<String, String> variables,
    int attempts) {}
