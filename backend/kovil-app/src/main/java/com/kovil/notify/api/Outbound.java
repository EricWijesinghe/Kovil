package com.kovil.notify.api;

import java.util.Map;

/**
 * A rendered message for one channel. {@code to} is a phone number, email address or push token.
 * {@code templateCode} and {@code variables} are set only for ALIMTALK (pre-approved Kakao
 * template).
 */
public record Outbound(
    NotifyChannel channel,
    String to,
    String title,
    String body,
    String templateCode,
    Map<String, String> variables) {

  public static Outbound plain(NotifyChannel channel, String to, String title, String body) {
    return new Outbound(channel, to, title, body, null, Map.of());
  }
}
