package com.kovil.notify.internal.email;

import com.kovil.notify.api.EmailTemplateKey;
import java.util.Map;

/** All copy for one locale: every template plus the shared footer and unsubscribe label. */
record LocaleCopy(Map<EmailTemplateKey, EmailCopy> templates, String footer, String unsubscribe) {}
