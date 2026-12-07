package com.kovil.integration.toss;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.payment.api.GatewayPayment;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class TossPayloadMapperReceiptTest {

  private static final String ORDER = "0190b2c4-7d1e-7a00-8000-000000000001";

  @Test
  void carriesCardSlipAndCashReceiptLinksWhenPresent() {
    var node =
        JsonMapper.shared()
            .readTree(
                """
                {"paymentKey":"pk_r","orderId":"%s","status":"DONE","totalAmount":1000,
                 "method":"카드","receipt":{"url":"https://toss.example/slip"},
                 "cashReceipt":{"receiptUrl":"https://toss.example/cash"}}
                """
                    .formatted(ORDER));

    GatewayPayment payment = TossPayloadMapper.toPayment(node);

    assertThat(payment.cardReceiptUrl()).isEqualTo("https://toss.example/slip");
    assertThat(payment.cashReceiptUrl()).isEqualTo("https://toss.example/cash");
  }

  @Test
  void missingLinksMapToNull() {
    var node =
        JsonMapper.shared()
            .readTree(
                """
                {"paymentKey":"pk_r","orderId":"%s","status":"DONE","totalAmount":1000,"method":"카드"}
                """
                    .formatted(ORDER));

    GatewayPayment payment = TossPayloadMapper.toPayment(node);

    assertThat(payment.cardReceiptUrl()).isNull();
    assertThat(payment.cashReceiptUrl()).isNull();
  }
}
