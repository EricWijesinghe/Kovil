package com.kovil.integration.toss;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.payment.api.GatewayPayment;
import com.kovil.payment.api.VirtualAccount;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class TossPayloadMapperPayMethodsTest {

  private static final String ORDER = "0190b2c4-7d1e-7a00-8000-000000000001";

  @Test
  void issuedVirtualAccountCarriesBankAccountAndDueDate() {
    var node =
        JsonMapper.shared()
            .readTree(
                """
                {"paymentKey":"pk_1","orderId":"%s","status":"WAITING_FOR_DEPOSIT",
                 "totalAmount":50000,"method":"가상계좌",
                 "virtualAccount":{"bankCode":"088","accountNumber":"110123456789",
                                   "dueDate":"2026-12-10T23:59:59+09:00"}}
                """
                    .formatted(ORDER));

    GatewayPayment pg = TossPayloadMapper.toPayment(node);

    assertThat(pg.method()).isEqualTo("VBANK");
    assertThat(pg.virtualAccount())
        .isEqualTo(
            new VirtualAccount("088", "110123456789", Instant.parse("2026-12-10T14:59:59Z")));
  }

  @Test
  void easyPayRecordsProviderAndNoAccount() {
    var node =
        JsonMapper.shared()
            .readTree(
                """
                {"paymentKey":"pk_2","orderId":"%s","status":"DONE","totalAmount":50000,
                 "method":"간편결제","easyPay":{"provider":"토스페이","amount":50000}}
                """
                    .formatted(ORDER));

    GatewayPayment pg = TossPayloadMapper.toPayment(node);

    assertThat(pg.method()).isEqualTo("EASY_PAY");
    assertThat(pg.easyPayProvider()).isEqualTo("토스페이");
    assertThat(pg.virtualAccount()).isNull();
  }

  @Test
  void cardPaymentHasNeitherProviderNorAccount() {
    var node =
        JsonMapper.shared()
            .readTree(
                """
                {"paymentKey":"pk_3","orderId":"%s","status":"DONE","totalAmount":50000,
                 "method":"카드"}
                """
                    .formatted(ORDER));

    GatewayPayment pg = TossPayloadMapper.toPayment(node);

    assertThat(pg.easyPayProvider()).isNull();
    assertThat(pg.virtualAccount()).isNull();
  }
}
