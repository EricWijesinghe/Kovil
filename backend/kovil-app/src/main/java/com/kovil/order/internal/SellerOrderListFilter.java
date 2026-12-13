package com.kovil.order.internal;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import org.springframework.http.HttpStatus;

/**
 * Validated filters of the seller order list: status tab, period start (최근 7일 etc.) and a search
 * over the order number and product titles. Null means no filter.
 */
record SellerOrderListFilter(OrderState status, Instant since, String search) {

  static final int SEARCH_MAX_LENGTH = 100;

  static SellerOrderListFilter of(String status, String since, String search) {
    return new SellerOrderListFilter(status(status), since(since), search(search));
  }

  /** ILIKE pattern for {@link #search}, wildcards escaped; null when there is no search. */
  String likePattern() {
    if (search == null) {
      return null;
    }
    String escaped = search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    return "%" + escaped + "%";
  }

  private static OrderState status(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      OrderState state = OrderState.valueOf(raw.strip());
      if (state != OrderState.PENDING_PAYMENT) {
        return state;
      }
    } catch (IllegalArgumentException ignored) {
      // falls through to the 400 below
    }
    throw invalid("Unknown status");
  }

  private static Instant since(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      return Instant.parse(raw.strip());
    } catch (DateTimeParseException e) {
      throw invalid("since must be an ISO-8601 instant");
    }
  }

  private static String search(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    String text = raw.strip();
    if (text.length() > SEARCH_MAX_LENGTH) {
      throw invalid("Search is limited to " + SEARCH_MAX_LENGTH + " characters");
    }
    return text;
  }

  private static ApiException invalid(String message) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, message);
  }
}
