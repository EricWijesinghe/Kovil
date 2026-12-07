package com.kovil.notify.internal;

import com.kovil.notify.api.DeliveryException;
import com.kovil.shared.crypto.BlindIndex;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Signed one-click unsubscribe tokens: {@code <userId>.<hmac>}. The HMAC comes from the blind-index
 * key under its own domain label, so no extra secret is needed.
 */
@Component
class UnsubscribeTokens {

  private static final String DOMAIN = "notify-unsubscribe";
  private static final char SEPARATOR = '.';

  private final BlindIndex blindIndex;
  private final String baseUrl;

  UnsubscribeTokens(
      BlindIndex blindIndex, @Value("${kovil.notify.email.public-base-url:}") String baseUrl) {
    this.blindIndex = blindIndex;
    this.baseUrl = baseUrl;
  }

  /** Absolute link for List-Unsubscribe and the footer. Fails closed when no public base URL. */
  String link(long userId) {
    if (baseUrl == null || baseUrl.isBlank()) {
      throw new DeliveryException("unsubscribe base url not configured");
    }
    return baseUrl + "/v1/notify/unsubscribe?token=" + token(userId);
  }

  String token(long userId) {
    return userId + String.valueOf(SEPARATOR) + blindIndex.of(DOMAIN, Long.toString(userId));
  }

  Optional<Long> verify(String token) {
    if (token == null) {
      return Optional.empty();
    }
    int dot = token.indexOf(SEPARATOR);
    if (dot <= 0) {
      return Optional.empty();
    }
    try {
      long userId = Long.parseLong(token.substring(0, dot));
      byte[] expected = token(userId).getBytes(StandardCharsets.UTF_8);
      byte[] given = token.getBytes(StandardCharsets.UTF_8);
      return MessageDigest.isEqual(expected, given) ? Optional.of(userId) : Optional.empty();
    } catch (NumberFormatException e) {
      return Optional.empty();
    }
  }
}
