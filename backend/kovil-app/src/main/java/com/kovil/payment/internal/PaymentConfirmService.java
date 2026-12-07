package com.kovil.payment.internal;

import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.PaymentDtos.ConfirmRequest;
import com.kovil.payment.api.PaymentDtos.ConfirmResult;
import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentGatewayUnavailableException;
import com.kovil.payment.api.PaymentRejectedException;
import com.kovil.payment.api.VirtualAccount;
import com.kovil.payment.internal.PaymentRepository.Intent;
import com.kovil.payment.internal.PaymentRepository.Payment;
import com.kovil.shared.idempotency.StoredResponse;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * Confirm path (ADR-031). Amount is checked against the stored intent before any Toss call. No DB
 * transaction is open during the Toss call; each state change runs in its own short transaction.
 */
@Service
public class PaymentConfirmService {

  private static final String DEFAULT_METHOD = "CARD";

  private final PaymentRepository repository;
  private final PaymentTransitions transitions;
  private final PaymentGateway gateway;
  private final Clock clock;
  private final ObjectMapper json;

  PaymentConfirmService(
      PaymentRepository repository,
      PaymentTransitions transitions,
      PaymentGateway gateway,
      Clock clock,
      ObjectMapper json) {
    this.repository = repository;
    this.transitions = transitions;
    this.gateway = gateway;
    this.clock = clock;
    this.json = json;
  }

  /** Idempotency wrapper entry: the stored body is the JSON of the result. */
  public StoredResponse confirmAsStored(long buyerId, ConfirmRequest request) {
    return new StoredResponse(200, json.writeValueAsString(confirm(buyerId, request)));
  }

  public ConfirmResult confirm(long buyerId, ConfirmRequest request) {
    Intent intent =
        repository
            .findIntentByOrder(request.orderId())
            .filter(i -> i.buyerId() == buyerId)
            .orElseThrow(
                () ->
                    new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "order not found"));
    if (intent.amountKrw() != request.amount()) {
      transitions.recordAmountMismatch(buyerId, intent, request.amount());
      throw new ApiException(
          HttpStatus.valueOf(422),
          PaymentErrors.PAYMENT_AMOUNT_MISMATCH,
          "amount does not match the order");
    }
    return switch (intent.state()) {
      case "CONFIRMED" -> result(intent);
      case "CONFIRMING" -> throw inProgress();
      case "CREATED" -> confirmCreated(intent, request);
      case "WAITING_FOR_DEPOSIT" -> waitingResult(intent);
      default -> throw notPayable();
    };
  }

  private ConfirmResult confirmCreated(Intent intent, ConfirmRequest request) {
    if (!intent.expiresAt().isAfter(Instant.now(clock))) {
      throw notPayable();
    }
    if (!transitions.claim(intent.id())) {
      throw inProgress();
    }
    GatewayPayment pg = callGateway(intent, request);
    return switch (transitions.apply(intent, pg)) {
      case CONFIRMED -> result(intent);
      case AMOUNT_MISMATCH ->
          throw new ApiException(
              HttpStatus.valueOf(422),
              PaymentErrors.PAYMENT_AMOUNT_MISMATCH,
              "payment provider amount does not match the order");
      case WAITING_FOR_DEPOSIT -> waitingResult(intent);
      case NEEDS_REVIEW -> throw notPayable();
      default ->
          throw new ApiException(
              HttpStatus.BAD_GATEWAY,
              PaymentErrors.TOSS_UNAVAILABLE,
              "payment provider has not approved; outcome pending");
    };
  }

  private GatewayPayment callGateway(Intent intent, ConfirmRequest request) {
    try {
      return gateway.confirm(
          request.paymentKey(), intent.orderId(), intent.amountKrw(), intent.id());
    } catch (PaymentRejectedException e) {
      transitions.markFailed(intent, e.code());
      throw new ApiException(
          HttpStatus.BAD_GATEWAY, PaymentErrors.TOSS_PAYMENT_DECLINED, e.getMessage());
    } catch (PaymentGatewayUnavailableException e) {
      throw new ApiException(
          HttpStatus.BAD_GATEWAY, PaymentErrors.TOSS_UNAVAILABLE, "payment provider unavailable");
    }
  }

  /** Builds the response from the stored payment row. Method falls back to CARD (see notes). */
  ConfirmResult result(Intent intent) {
    Payment payment =
        repository
            .findPaymentByIntent(intent.id())
            .orElseThrow(() -> new IllegalStateException("confirmed intent without payment"));
    String method = payment.method() == null ? DEFAULT_METHOD : payment.method();
    return new ConfirmResult(
        intent.orderId(),
        "PAID",
        payment.id(),
        payment.amountKrw(),
        method,
        payment.approvedAt(),
        null);
  }

  /** Virtual account issued, deposit pending. Same answer on every confirm (replay-safe). */
  private ConfirmResult waitingResult(Intent intent) {
    VirtualAccount va =
        repository
            .findVirtualAccount(intent.id())
            .orElseThrow(() -> new IllegalStateException("waiting intent without account"));
    return new ConfirmResult(
        intent.orderId(), "WAITING_FOR_DEPOSIT", null, intent.amountKrw(), "VBANK", null, va);
  }

  private static ApiException inProgress() {
    return new ApiException(
        HttpStatus.CONFLICT, PaymentErrors.PAYMENT_IN_PROGRESS, "payment is being confirmed");
  }

  private static ApiException notPayable() {
    return new ApiException(
        HttpStatus.CONFLICT,
        PaymentErrors.ORDER_NOT_PAYABLE,
        "order is not payable or has expired");
  }
}
