package com.kovil.telecom.internal;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.id.Ids;
import com.kovil.telecom.api.TelecomDtos.Applicant;
import com.kovil.telecom.api.TelecomDtos.OrderView;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Lead creation and handoff. Order stays PENDING when the partner is unreachable; no stock is held.
 */
@Service("telecomOrderService") // "orderService" is the order module bean
public class OrderService {

  static final int ERROR_MAX = 500;

  private final ListingRepository listings;
  private final PartnerRepository partners;
  private final OrderRepository orders;
  private final HandoffClient handoff;
  private final FieldCipher cipher;

  public OrderService(
      ListingRepository listings,
      PartnerRepository partners,
      OrderRepository orders,
      HandoffClient handoff,
      FieldCipher cipher) {
    this.listings = listings;
    this.partners = partners;
    this.orders = orders;
    this.handoff = handoff;
    this.cipher = cipher;
  }

  /** Eligibility is re-checked server side; the client's filter is never trusted. */
  public OrderView place(long userId, UUID listingId, Applicant applicant) {
    ListingRow listing =
        listings
            .findById(listingId)
            .filter(ListingRow::orderable)
            .orElseThrow(TelecomErrors::listingNotFound);
    List<String> reasons = Eligibility.reasons(listing, applicant);
    if (!reasons.isEmpty()) {
      throw TelecomErrors.notEligible(reasons);
    }
    PartnerRow partner =
        partners.findById(listing.partnerId()).orElseThrow(TelecomErrors::partnerNotFound);
    UUID orderId = Ids.newUuidV7();
    orders.insertPending(orderId, userId, listing.id(), listing.partnerId(), listing.priceKrw());
    attemptHandoff(orderId, partner, listing);
    return toView(orders.findById(orderId).orElseThrow(TelecomErrors::orderNotFound));
  }

  public List<OrderView> listFor(long userId) {
    return orders.listForUser(userId).stream().map(OrderService::toView).toList();
  }

  private void attemptHandoff(UUID orderId, PartnerRow partner, ListingRow listing) {
    try {
      String secret = cipher.decrypt(partner.webhookSecretEnc());
      String ref =
          handoff.send(partner.handoffUrl(), secret, orderId, listing.sku(), listing.priceKrw());
      orders.markHandedOff(orderId, ref);
    } catch (HandoffException e) {
      orders.markHandoffFailed(orderId, truncate(e.getMessage()));
    }
  }

  static OrderView toView(OrderRow row) {
    return new OrderView(
        row.id(),
        row.listingId(),
        row.status(),
        row.priceKrw(),
        row.partnerRef(),
        row.createdAt().toInstant());
  }

  private static String truncate(String message) {
    return message.length() <= ERROR_MAX ? message : message.substring(0, ERROR_MAX);
  }
}
