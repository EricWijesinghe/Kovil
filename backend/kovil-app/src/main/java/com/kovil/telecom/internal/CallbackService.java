package com.kovil.telecom.internal;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.telecom.api.TelecomEvents.PartnerCommissionAccrued;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/** Verifies, dedupes and applies partner status callbacks; books commission on activation. */
@Service
public class CallbackService {

  private final PartnerRepository partners;
  private final OrderRepository orders;
  private final CallbackRepository callbacks;
  private final CommissionRepository commissions;
  private final FieldCipher cipher;
  private final ObjectMapper json;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  public CallbackService(
      PartnerRepository partners,
      OrderRepository orders,
      CallbackRepository callbacks,
      CommissionRepository commissions,
      FieldCipher cipher,
      ObjectMapper json,
      ApplicationEventPublisher events,
      Clock clock) {
    this.partners = partners;
    this.orders = orders;
    this.callbacks = callbacks;
    this.commissions = commissions;
    this.cipher = cipher;
    this.json = json;
    this.events = events;
    this.clock = clock;
  }

  /** Unknown and disabled partners are rejected like a bad signature, so they cannot be probed. */
  @Transactional
  public void apply(String partnerCode, byte[] rawBody, String timestamp, String signature) {
    PartnerRow partner =
        partners
            .findByCode(partnerCode)
            .filter(PartnerRow::enabled)
            .orElseThrow(TelecomErrors::badSignature);
    String secret = cipher.decrypt(partner.webhookSecretEnc());
    if (!PartnerSigner.verify(
        secret, timestamp, signature, rawBody, clock.instant().getEpochSecond())) {
      throw TelecomErrors.badSignature();
    }
    CallbackBody body = parse(rawBody);
    OrderStatus next = reportable(body.status());
    OrderRow order =
        orders
            .findById(body.orderId())
            .filter(o -> o.partnerId().equals(partner.id()))
            .orElseThrow(TelecomErrors::orderNotFound);
    if (callbacks.insertIfNew(partner.id(), body.eventId(), body.orderId(), next) == 0) {
      return;
    }
    OrderStatus current = OrderStatus.valueOf(order.status());
    if (!current.canMoveTo(next) || orders.transition(order.id(), current, next) != 1) {
      throw TelecomErrors.stateConflict();
    }
    accrue(partner, order, current, next);
  }

  /** Activation books a receivable; cancelling an activated line reverses it as a payable. */
  private void accrue(PartnerRow partner, OrderRow order, OrderStatus from, OrderStatus to) {
    if (to == OrderStatus.ACTIVATED && order.commissionKrw() > 0) {
      commissions.insert(order.id(), partner.id(), "RECEIVABLE", order.commissionKrw());
      events.publishEvent(
          new PartnerCommissionAccrued(order.id(), partner.code(), order.commissionKrw()));
    } else if (from == OrderStatus.ACTIVATED
        && to == OrderStatus.CANCELLED
        && order.commissionKrw() > 0) {
      commissions.insert(order.id(), partner.id(), "PAYABLE", order.commissionKrw());
    }
  }

  private CallbackBody parse(byte[] rawBody) {
    try {
      CallbackBody body = json.readValue(rawBody, CallbackBody.class);
      if (body.eventId() == null || body.eventId().isBlank() || body.orderId() == null) {
        throw TelecomErrors.invalidCallback();
      }
      return body;
    } catch (JacksonException e) {
      throw TelecomErrors.invalidCallback();
    }
  }

  private static OrderStatus reportable(String status) {
    try {
      OrderStatus next = OrderStatus.valueOf(status);
      if (!next.isPartnerReportable()) {
        throw TelecomErrors.invalidCallback();
      }
      return next;
    } catch (IllegalArgumentException e) {
      throw TelecomErrors.invalidCallback();
    }
  }
}
