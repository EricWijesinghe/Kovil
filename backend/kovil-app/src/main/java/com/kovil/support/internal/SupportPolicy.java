package com.kovil.support.internal;

import com.kovil.support.api.SupportCategory;
import com.kovil.support.api.SupportDtos;
import com.kovil.support.api.SupportSource;
import com.kovil.support.api.SupportStatus;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Ticket state rules and attachment key checks. Pure functions, no I/O. */
final class SupportPolicy {

  static final String KEY_PREFIX = "support/";
  private static final String PURCHASE_CONFIRMED = "PURCHASE_CONFIRMED";
  private static final Pattern KEY_BODY = Pattern.compile("^support/[A-Za-z0-9._/-]{1,300}$");
  private static final Set<SupportStatus> STAFF_TARGETS =
      EnumSet.of(
          SupportStatus.IN_PROGRESS,
          SupportStatus.WAITING_CUSTOMER,
          SupportStatus.RESOLVED,
          SupportStatus.CLOSED);

  private SupportPolicy() {}

  /** A customer reply reopens a waiting or resolved ticket. Closed tickets take no replies. */
  static SupportStatus afterCustomerReply(SupportStatus current) {
    requireNotClosed(current);
    boolean reopen = current == SupportStatus.WAITING_CUSTOMER || current == SupportStatus.RESOLVED;
    return reopen ? SupportStatus.IN_PROGRESS : current;
  }

  /** A staff reply hands the ball back to the customer. */
  static SupportStatus afterStaffReply(SupportStatus current) {
    requireNotClosed(current);
    return SupportStatus.WAITING_CUSTOMER;
  }

  static void requireStaffTarget(SupportStatus current, SupportStatus target) {
    if (!STAFF_TARGETS.contains(target)) {
      throw SupportErrors.conflict(
          SupportErrors.ILLEGAL_TRANSITION, "status cannot be set to OPEN");
    }
    if (current == SupportStatus.CLOSED && target != SupportStatus.CLOSED) {
      throw SupportErrors.conflict(SupportErrors.ILLEGAL_TRANSITION, "ticket is closed");
    }
  }

  /** Keeps the first resolution time; clears it when the ticket is reopened. */
  static Instant resolvedAt(SupportStatus status, Instant current, Instant now) {
    boolean done = status == SupportStatus.RESOLVED || status == SupportStatus.CLOSED;
    if (!done) {
      return null;
    }
    return current != null ? current : now;
  }

  /** Customer keys must sit under support/{userId}/, staff keys under support/. */
  static List<String> validKeys(List<String> keys, String prefix) {
    if (keys == null) {
      return List.of();
    }
    if (keys.size() > SupportDtos.MAX_ATTACHMENTS) {
      throw SupportErrors.invalid("too many attachments");
    }
    for (String key : keys) {
      if (!key.startsWith(prefix) || key.contains("..") || !KEY_BODY.matcher(key).matches()) {
        throw SupportErrors.invalid("attachment key invalid");
      }
    }
    return keys;
  }

  /**
   * Seller silence is only a ticket before purchase confirmation; later defects stay in seller
   * chat. The status literal mirrors orders.status, which this module does not import.
   */
  static void checkSellerNoResponse(SupportCategory category, SupportSource source, String status) {
    if (category != SupportCategory.SELLER_NO_RESPONSE) {
      return;
    }
    if (source != SupportSource.ORDER) {
      throw SupportErrors.invalid("seller-no-response needs an order");
    }
    if (PURCHASE_CONFIRMED.equals(status)) {
      throw SupportErrors.invalid("purchase confirmed, use the seller chat");
    }
  }

  static String customerPrefix(long userId) {
    return KEY_PREFIX + userId + "/";
  }

  private static void requireNotClosed(SupportStatus current) {
    if (current == SupportStatus.CLOSED) {
      throw SupportErrors.conflict(SupportErrors.ILLEGAL_TRANSITION, "ticket is closed");
    }
  }
}
