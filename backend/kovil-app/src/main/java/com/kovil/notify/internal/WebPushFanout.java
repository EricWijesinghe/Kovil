package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.notify.internal.WebPushSubscriptionRepository.Subscription;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Push channel for installed PWAs: sends one message to each of the user's web subscriptions.
 * Expired subscriptions (404/410) are revoked. Off when VAPID keys are not configured.
 */
@Component
class WebPushFanout {

  /** The service worker opens this path when the notification is tapped. */
  static final String OPEN_PATH = "/inbox";

  /** One RFC 8291 record is 4096 bytes; keep text well under it (Korean is 3 bytes per char). */
  static final int MAX_TITLE_CHARS = 120;

  static final int MAX_BODY_CHARS = 900;

  private final WebPushSubscriptionRepository subscriptions;
  private final WebPushSender sender;
  private final ObjectMapper json;

  WebPushFanout(
      WebPushSubscriptionRepository subscriptions, WebPushSender sender, ObjectMapper json) {
    this.subscriptions = subscriptions;
    this.sender = sender;
    this.json = json;
  }

  /** Active subscriptions for the user, or none when web push is off. */
  List<Subscription> targets(long userId) {
    return sender.enabled() ? subscriptions.activeFor(userId) : List.of();
  }

  /** Returns a provider id for the first accepted send; throws when none was accepted. */
  String deliver(List<Subscription> targets, String title, String body) {
    Map<String, String> message = new LinkedHashMap<>();
    message.put("title", clip(title, MAX_TITLE_CHARS));
    message.put("body", clip(body, MAX_BODY_CHARS));
    message.put("url", OPEN_PATH);
    String payload = json.writeValueAsString(message);
    String accepted = null;
    DeliveryException failure = null;
    for (Subscription s : targets) {
      try {
        if (sender.send(s.endpoint(), s.p256dh(), s.auth(), payload) == WebPushSender.Result.GONE) {
          subscriptions.revokeById(s.id());
        } else if (accepted == null) {
          accepted = "webpush:" + s.id();
        }
      } catch (DeliveryException e) {
        failure = e;
      }
    }
    if (accepted == null) {
      throw failure != null ? failure : new DeliveryException("no live web push subscription");
    }
    return accepted;
  }

  private static String clip(String text, int max) {
    if (text == null || text.length() <= max) {
      return text;
    }
    int end = Character.isHighSurrogate(text.charAt(max - 2)) ? max - 2 : max - 1;
    return text.substring(0, end) + "…";
  }
}
