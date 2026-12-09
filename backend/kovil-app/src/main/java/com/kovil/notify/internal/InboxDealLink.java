package com.kovil.notify.internal;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wishlist deal rows carry their product and discount rate in the in-app link, for example {@code
 * /product/{publicId}?discount=20}. The inbox table has no extra columns for them.
 */
final class InboxDealLink {

  private static final String UUID_PATTERN =
      "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
  private static final Pattern LINK =
      Pattern.compile("^/product/(" + UUID_PATTERN + ")(?:\\?discount=(\\d{1,2}))?$");
  private static final int MIN_DISCOUNT = 1;
  private static final int MAX_DISCOUNT = 99;

  private InboxDealLink() {}

  /** Link for a price-drop alert; the discount is left out when it is not a usable rate. */
  static String forDeal(String productId, String percent) {
    Integer discount = parseRate(percent);
    return "/product/" + productId + (discount == null ? "" : "?discount=" + discount);
  }

  static Optional<UUID> productId(String deepLink) {
    Matcher m = match(deepLink);
    return m == null ? Optional.empty() : Optional.of(UUID.fromString(m.group(1)));
  }

  /** Discount rate in 1..99 from the link, or null when absent. */
  static Integer discount(String deepLink) {
    Matcher m = match(deepLink);
    return m == null || m.group(2) == null ? null : parseRate(m.group(2));
  }

  private static Matcher match(String deepLink) {
    if (deepLink == null) {
      return null;
    }
    Matcher m = LINK.matcher(deepLink);
    return m.matches() ? m : null;
  }

  /** Parses a discount rate; null when it is not a whole number in range. */
  private static Integer parseRate(String percent) {
    if (percent == null) {
      return null;
    }
    try {
      int value = Integer.parseInt(percent);
      return value >= MIN_DISCOUNT && value <= MAX_DISCOUNT ? value : null;
    } catch (NumberFormatException ex) {
      return null;
    }
  }
}
