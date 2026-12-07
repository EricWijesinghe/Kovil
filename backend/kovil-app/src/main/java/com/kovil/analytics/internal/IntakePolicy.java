package com.kovil.analytics.internal;

import com.kovil.analytics.api.AnalyticsDtos.ClientEvent;
import com.kovil.analytics.api.AnalyticsDtos.IntakeBatch;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/** Pure checks for client batches. Returns no rows when consent is absent (nothing is stored). */
final class IntakePolicy {

  static final int MAX_BATCH = 50;
  static final String INVALID = "ANALYTICS_INVALID_EVENT";

  private IntakePolicy() {}

  static List<ValidEvent> validate(IntakeBatch batch) {
    if (batch == null || batch.events() == null || batch.events().isEmpty()) {
      throw invalid("events must not be empty");
    }
    if (batch.events().size() > MAX_BATCH) {
      throw invalid("batch exceeds " + MAX_BATCH + " events");
    }
    if (!batch.consent()) {
      return List.of();
    }
    if (batch.anonId() == null) {
      throw invalid("anonId is required with consent");
    }
    return batch.events().stream().map(e -> toValid(e, batch)).toList();
  }

  private static ValidEvent toValid(ClientEvent event, IntakeBatch batch) {
    EventType type = clientType(event);
    if (event.productId() == null || event.productId() <= 0) {
      throw invalid("productId must be positive");
    }
    return new ValidEvent(type, event.productId(), batch.anonId(), batch.clickId());
  }

  private static EventType clientType(ClientEvent event) {
    if (event == null || event.type() == null) {
      throw invalid("event type is required");
    }
    EventType type = parseType(event.type());
    if (type == null || !type.clientSent()) {
      throw invalid("event type not accepted from clients");
    }
    return type;
  }

  private static EventType parseType(String raw) {
    try {
      return EventType.valueOf(raw.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException unknown) {
      return null;
    }
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, INVALID, detail);
  }

  /** A client event ready to store. {@code clickId} may be null. */
  record ValidEvent(EventType type, long productId, UUID anonId, UUID clickId) {}
}
