package com.kovil.notify.internal;

import com.kovil.notify.internal.DeviceTokenRepository.PendingTicket;
import com.kovil.shared.scheduling.HeartbeatJob;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Pulls Expo receipts for tickets older than 15 min. DeviceNotRegistered revokes that token so it
 * is never sent to again. Tickets are dropped once a receipt is final or after 24 h (Expo's
 * window).
 */
@Component
class PushReceiptChecker {

  static final Duration RECEIPT_DELAY = Duration.ofMinutes(15);
  static final Duration RECEIPT_WINDOW = Duration.ofHours(24);
  static final int BATCH_SIZE = 300;

  private final DeviceTokenRepository devices;
  private final ObjectProvider<ExpoPushGateway> expo;
  private final Clock clock;

  PushReceiptChecker(
      DeviceTokenRepository devices, ObjectProvider<ExpoPushGateway> expo, Clock clock) {
    this.devices = devices;
    this.expo = expo;
    this.clock = clock;
  }

  @HeartbeatJob("push-receipt-check")
  @Scheduled(fixedDelayString = "${kovil.notify.push.receipt-poll-ms:900000}")
  void check() {
    ExpoPushGateway gateway = expo.getIfAvailable();
    Instant now = clock.instant();
    devices.deleteTicketsOlderThan(now.minus(RECEIPT_WINDOW));
    if (gateway == null) {
      return;
    }
    List<PendingTicket> batch = devices.pendingTickets(now.minus(RECEIPT_DELAY), BATCH_SIZE);
    if (batch.isEmpty()) {
      return;
    }
    List<String> ids = batch.stream().map(PendingTicket::ticketId).toList();
    prune(batch, gateway.receipts(ids));
  }

  /** Revokes dead tokens and deletes every ticket that has a final receipt. */
  void prune(List<PendingTicket> batch, Map<String, ExpoPushGateway.Receipt> receipts) {
    List<String> done = new ArrayList<>();
    for (PendingTicket ticket : batch) {
      ExpoPushGateway.Receipt receipt = receipts.get(ticket.ticketId());
      if (receipt == null) {
        continue;
      }
      if (receipt.deviceNotRegistered()) {
        devices.revokeById(ticket.deviceTokenId());
      }
      done.add(ticket.ticketId());
    }
    if (!done.isEmpty()) {
      devices.deleteTickets(done);
    }
  }
}
