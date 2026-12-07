package com.kovil.notify.internal.email;

import java.util.List;

/**
 * One template's text for one locale. Placeholders are {name}; values are HTML-escaped on render.
 */
record EmailCopy(String subject, String heading, List<String> paragraphs) {

  static EmailCopy of(String subject, String heading, String... paragraphs) {
    return new EmailCopy(subject, heading, List.of(paragraphs));
  }
}
