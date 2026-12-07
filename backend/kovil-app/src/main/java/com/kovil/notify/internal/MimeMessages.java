package com.kovil.notify.internal;

import com.kovil.notify.api.Outbound;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

/**
 * Raw MIME for SES so List-Unsubscribe headers and the HTML alternative can be sent. Headers are
 * CR/LF-stripped; bodies are base64 so no line can be re-interpreted by a relay. shortcut: subject
 * encoded-word is single-block; subjects over ~40 Hangul/CJK chars would exceed RFC 2047's 75-char
 * limit. Upgrade to folded encoded-words if subjects grow.
 */
final class MimeMessages {

  private static final String CRLF = "\r\n";
  private static final String UNSUBSCRIBE_POST = "List-Unsubscribe=One-Click";

  private MimeMessages() {}

  static String build(String from, Outbound message) {
    StringBuilder sb = new StringBuilder();
    header(sb, "From", from);
    header(sb, "To", message.to());
    header(sb, "Subject", encodeSubject(message.title()));
    header(sb, "MIME-Version", "1.0");
    if (message.listUnsubscribeUrl() != null) {
      header(sb, "List-Unsubscribe", "<" + message.listUnsubscribeUrl() + ">");
      header(sb, "List-Unsubscribe-Post", UNSUBSCRIBE_POST);
    }
    if (message.html() == null) {
      part(sb, "text/plain", message.body());
    } else {
      String boundary = "kovil-" + UUID.randomUUID();
      sb.append("Content-Type: multipart/alternative; boundary=\"")
          .append(boundary)
          .append('"')
          .append(CRLF)
          .append(CRLF);
      sb.append("--").append(boundary).append(CRLF);
      part(sb, "text/plain", message.body());
      sb.append("--").append(boundary).append(CRLF);
      part(sb, "text/html", message.html());
      sb.append("--").append(boundary).append("--").append(CRLF);
    }
    return sb.toString();
  }

  private static void part(StringBuilder sb, String type, String content) {
    sb.append("Content-Type: ").append(type).append("; charset=UTF-8").append(CRLF);
    sb.append("Content-Transfer-Encoding: base64").append(CRLF).append(CRLF);
    sb.append(Base64.getMimeEncoder().encodeToString(content.getBytes(StandardCharsets.UTF_8)));
    sb.append(CRLF);
  }

  private static void header(StringBuilder sb, String name, String value) {
    sb.append(name).append(": ").append(value.replaceAll("[\r\n]", " ")).append(CRLF);
  }

  private static String encodeSubject(String subject) {
    if (subject.chars().allMatch(c -> c < 0x80)) {
      return subject;
    }
    return "=?UTF-8?B?"
        + Base64.getEncoder().encodeToString(subject.getBytes(StandardCharsets.UTF_8))
        + "?=";
  }
}
