package com.kovil.money;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.api.OrderDtos.ShipmentRequest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Seller ship accepts a lower-case courier code and stores the upper-case enum name. */
class CourierCodeCaseIT extends MoneyFlowSupport {

  @Test
  void lowerCaseCarrierCodeIsAcceptedAndStoredUpperCase() {
    long buyer = newUser();
    long seller = newUser();
    approvedSeller(seller);
    Sku sku = liveSku(seller, 30_000, 2);
    setCart(buyer, sku, 1);
    UUID orderId = checkout.create(buyer, UUID.randomUUID(), List.of(), 0).orderId();
    payAndAwaitPaid(buyer, orderId, 30_000L, "pk_money_courier_case");
    UUID sellerOrder = sellerOrderId(orderId, seller);
    sellerOrders.markPreparing(seller, sellerOrder);

    var shipped =
        sellerOrders.markShipped(
            seller, sellerOrder, new ShipmentRequest("cj_logistics", "IT-COURIER-CASE"));

    assertThat(shipped.shipment().carrierCode()).isEqualTo("CJ_LOGISTICS");
  }
}
