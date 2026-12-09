package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.payment.api.PaymentDtos.ConfirmRequest;
import com.kovil.payment.api.PaymentDtos.ConfirmResult;
import com.kovil.payment.api.RefundAccount;
import com.kovil.payment.api.RefundAccountBody;
import com.kovil.payment.api.VirtualAccount;
import com.kovil.payment.internal.TossWebhookService;
import com.kovil.returns.api.ReturnDtos.CreateReturnRequest;
import com.kovil.returns.api.ReturnKind;
import com.kovil.returns.api.ReturnReason;
import com.kovil.returns.internal.ReturnQuoteService.RequestedLine;
import com.kovil.shared.web.ApiException;
import com.kovil.shipping.api.ShipmentApi;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Virtual account: issue, deposit webhook, PAID, cancel with a refund account. */
class VirtualAccountRefundIT extends MoneyFlowSupport {

  @Autowired private ShipmentApi shipments;

  private static final String PAYMENT_KEY = "pk_money_va_1";
  // 40,000 of items plus 3,000 shipping: the single seller group is under the free-shipping
  // threshold.
  private static final long AMOUNT = 43_000L;

  @Autowired private TossWebhookService webhooks;

  @Test
  void depositThenCancelRefundsToTheBuyersAccountAndRefusesWithoutIt() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, AMOUNT, 3);
    setCart(buyer, sku, 1);
    UUID orderId = checkout.create(buyer, UUID.randomUUID(), List.of(), 0).orderId();

    toss.issueVirtualAccount(
        orderId, new VirtualAccount("088", "110123456789", Instant.now().plus(Duration.ofDays(1))));
    ConfirmResult waiting =
        payments.confirm(buyer, new ConfirmRequest(PAYMENT_KEY, orderId, AMOUNT));
    assertThat(waiting.status()).isEqualTo("WAITING_FOR_DEPOSIT");
    assertThat(orderStatus(orderId)).isEqualTo("PENDING_PAYMENT");

    toss.deposit(PAYMENT_KEY);
    webhooks.receive(depositWebhook(orderId, PAYMENT_KEY).getBytes(StandardCharsets.UTF_8), "sig");
    await("order PAID after deposit", () -> "PAID".equals(orderStatus(orderId)));
    assertThat(captured(orderId)).isEqualTo(AMOUNT);

    // Toss will not cancel a virtual-account payment without a refund account: refused, no PG call.
    assertThatThrownBy(() -> orders.cancel(buyer, orderId, null)).isInstanceOf(ApiException.class);
    assertThat(orderStatus(orderId)).isEqualTo("PAID");
    assertThat(tossCancels()).isEmpty();

    // Malformed accounts never reach the order: they fail validation first.
    assertThatThrownBy(() -> new RefundAccount("088", "12", "Kim Minsu"))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> new RefundAccount("088", "1101234567", "Kim 9"))
        .isInstanceOf(ApiException.class);

    RefundAccount account = new RefundAccount("088", "1101234567890", "Kim Minsu");
    orders.cancel(buyer, orderId, null, account);

    assertThat(orderStatus(orderId)).isEqualTo("CANCELLED");
    assertThat(tossCancels())
        .singleElement()
        .satisfies(
            c -> {
              assertThat(c.amountKrw()).isEqualTo(AMOUNT);
              assertThat(c.account()).isEqualTo(account);
            });
    assertThat(refunded(orderId)).isEqualTo(captured(orderId));
    assertThat(sealedAccount(orderId)).doesNotContain("1101234567890");
    assertThat(unbalancedJournals()).isZero();
    assertThat(ledgerTotal()).isZero();
  }

  /**
   * A partial return of a virtual-account order: the request must carry the account, and the Toss
   * cancel refunds exactly the quote to that account.
   */
  @Test
  void virtualAccountReturnNeedsAnAccountAndRefundsToIt() {
    long buyer = newUser();
    long seller = newUser();
    Sku sku = liveSku(seller, AMOUNT, 3);
    setCart(buyer, sku, 1);
    UUID orderId = checkout.create(buyer, UUID.randomUUID(), List.of(), 0).orderId();
    payByVirtualAccount(buyer, orderId, "pk_money_va_2");

    UUID sellerOrder = sellerOrderId(orderId, seller);
    sellerOrders.markPreparing(seller, sellerOrder);
    sellerOrders.markShipped(
        seller, sellerOrder, new ShipmentRequest("CJ_LOGISTICS", "IT-VA-TRACK-D"));
    await(
        "carrier poll marks the seller order DELIVERED",
        DELIVERY_WAIT,
        () -> "DELIVERED".equals(sellerOrderStatus(orderId, seller)));

    assertThat(
            quotes
                .quote(buyer, orderId, List.of(new RequestedLine(orderLineId(orderId, sku), 1)))
                .refundAccountRequired())
        .isTrue();
    CreateReturnRequest noAccount =
        new CreateReturnRequest(
            orderLineId(orderId, sku),
            ReturnKind.RETURN,
            ReturnReason.SIZE_MISMATCH,
            null,
            1,
            null,
            List.of(),
            null);
    assertThatThrownBy(() -> returns.request(buyer, orderId, noAccount))
        .isInstanceOf(ApiException.class);

    RefundAccountBody body = new RefundAccountBody("088", "1101234567890", "Kim Minsu");
    assertThat(completeReturn(buyer, seller, orderId, sku, body)).isEqualTo(AMOUNT);
    assertThat(tossCancels())
        .singleElement()
        .satisfies(
            c -> {
              assertThat(c.amountKrw()).isEqualTo(AMOUNT);
              assertThat(c.account()).isEqualTo(body.toAccount());
            });
    assertThat(returnAccountSealed(orderId)).doesNotContain("1101234567890");
    // Close the order: the purchase-confirm sweep in the shared test DB must not find our rows.
    shipments.confirmPurchase(buyer, orderId);
    assertThat(unbalancedJournals()).isZero();
  }

  private void payByVirtualAccount(long buyer, UUID orderId, String paymentKey) {
    toss.issueVirtualAccount(
        orderId, new VirtualAccount("088", "110123456789", Instant.now().plus(Duration.ofDays(1))));
    ConfirmResult waiting =
        payments.confirm(buyer, new ConfirmRequest(paymentKey, orderId, AMOUNT));
    assertThat(waiting.status()).isEqualTo("WAITING_FOR_DEPOSIT");
    toss.deposit(paymentKey);
    webhooks.receive(depositWebhook(orderId, paymentKey).getBytes(StandardCharsets.UTF_8), "sig");
    await("order PAID after deposit", () -> "PAID".equals(orderStatus(orderId)));
  }

  private String returnAccountSealed(UUID orderId) {
    byte[] sealed =
        jdbc.sql(
                """
                SELECT refund_account_enc FROM return_request
                 WHERE order_id = :o AND refund_account_enc IS NOT NULL
                """)
            .param("o", orderId)
            .query(byte[].class)
            .single();
    return new String(sealed, StandardCharsets.ISO_8859_1);
  }

  /** Raw bytes of the sealed refund account, as text, for the at-rest check. */
  private String sealedAccount(UUID orderId) {
    byte[] sealed =
        jdbc.sql(
                """
                SELECT r.refund_account_enc FROM payment_refund r
                  JOIN payment p ON p.id = r.payment_id
                  JOIN payment_intent i ON i.id = p.intent_id
                 WHERE i.order_id = :o AND r.refund_account_enc IS NOT NULL
                """)
            .param("o", orderId)
            .query(byte[].class)
            .single();
    return new String(sealed, StandardCharsets.ISO_8859_1);
  }

  private static String depositWebhook(UUID orderId, String paymentKey) {
    return """
        {"eventType":"PAYMENT_STATUS_CHANGED","createdAt":"2026-12-08T10:00:00+09:00",
         "data":{"paymentKey":"%s","orderId":"%s","status":"DONE"}}
        """
        .formatted(paymentKey, orderId);
  }
}
