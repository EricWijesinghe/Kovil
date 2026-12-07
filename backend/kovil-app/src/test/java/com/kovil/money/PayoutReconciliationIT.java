package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.money.MoneyFakesConfig.FakeTossPayout;
import com.kovil.order.api.OrderDtos.ShipmentRequest;
import com.kovil.settlement.api.SettlementDtos.AccountRequest;
import com.kovil.settlement.api.SettlementDtos.BatchView;
import com.kovil.settlement.internal.PayoutAccountService;
import com.kovil.settlement.internal.PayoutBatchService;
import com.kovil.settlement.internal.PayoutService;
import com.kovil.settlement.internal.ReconciliationService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shipping.api.ShipmentApi;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Purchase confirm releases the payable; a payout batch reaches the Toss mock; no recon breaks. */
class PayoutReconciliationIT extends MoneyFlowSupport {

  @Autowired private ShipmentApi shipments;
  @Autowired private PayoutAccountService payoutAccounts;
  @Autowired private PayoutBatchService payoutBatches;
  @Autowired private PayoutService payouts;
  @Autowired private ReconciliationService reconciliation;
  @Autowired private FakeTossPayout tossPayout;

  @Test
  void confirmedPurchaseReleasesPayableAndPayoutReachesTossWithNoBreaks() {
    long buyer = newUser();
    long seller = newUser();
    long proposer = newUser();
    long approver = newUser();
    Sku sku = liveSku(seller, 50_000, 3);
    setCart(buyer, sku, 1);
    UUID orderId = checkout.create(buyer, UUID.randomUUID(), List.of(), 0).orderId();
    payAndAwaitPaid(buyer, orderId, 50_000L, "pk_money_payout_1");

    UUID sellerOrder = sellerOrderId(orderId, seller);
    sellerOrders.markPreparing(seller, sellerOrder);
    sellerOrders.markShipped(
        seller, sellerOrder, new ShipmentRequest("CJ_LOGISTICS", "IT-PAYOUT-D"));
    await(
        "carrier poll marks the seller order DELIVERED",
        DELIVERY_WAIT,
        () -> "DELIVERED".equals(sellerOrderStatus(orderId, seller)));
    assertThat(payableBalance(seller)).isZero();

    shipments.confirmPurchase(buyer, orderId);
    // Seller payable is a credit (negative); the released amount is net of the platform commission.
    long payable = netPayable(sellerOrder);
    assertThat(payable).isPositive().isLessThan(50_000L);
    assertThat(-payableBalance(seller)).isEqualTo(payable);

    payoutAccounts.save(seller, new AccountRequest("088", "1101234567890"));
    // The hold runs 24h from account registration; backdate the seeded row instead of waiting.
    jdbc.sql(
            "UPDATE seller_payout_account SET set_at = now() - interval '2 days' WHERE user_id = :s")
        .param("s", seller)
        .update();
    BatchView batch = payoutBatches.propose(new Actor(proposer, EnumSet.of(Role.ADMIN)));
    assertThat(batch.proposed()).isPositive();
    UUID payout = payoutOf(seller);

    payouts.approve(new Actor(approver, EnumSet.of(Role.ADMIN)), payout, null);

    assertThat(payoutStatus(payout)).isEqualTo("SENT");
    assertThat(payableBalance(seller)).isZero();
    assertThat(tossPayout.submitted())
        .anySatisfy(
            command -> {
              assertThat(command.amountKrw()).isEqualTo(payable);
              assertThat(command.bankCode()).isEqualTo("088");
            });

    var report = reconciliation.report(LocalDate.now(ZoneId.of("Asia/Seoul")));
    assertThat(report.unbalancedJournals()).isZero();
    assertThat(report.differenceKrw()).isZero();
    assertThat(unbalancedJournals()).isZero();
    assertThat(ledgerTotal()).isZero();
  }

  /** Seller-side net of the settlement line: gross minus commission minus PG fee. */
  private long netPayable(UUID sellerOrder) {
    return jdbc.sql("SELECT payable_krw FROM seller_settlement WHERE seller_order_id = :id")
        .param("id", sellerOrder)
        .query(Long.class)
        .single();
  }

  private UUID payoutOf(long seller) {
    return jdbc.sql("SELECT id FROM payout WHERE seller_id = :s ORDER BY id DESC LIMIT 1")
        .param("s", seller)
        .query(UUID.class)
        .single();
  }

  private String payoutStatus(UUID payout) {
    return jdbc.sql("SELECT status FROM payout WHERE id = :id")
        .param("id", payout)
        .query(String.class)
        .single();
  }
}
