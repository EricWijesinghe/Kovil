package com.kovil.integration.toss;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class TossPayloadMapperCancelTest {

  @Test
  void approvalNoIsTheLatestCancelTransactionKey() {
    var node =
        JsonMapper.shared()
            .readTree(
                """
                {"cancels":[{"transactionKey":"TX-1"},{"transactionKey":"TX-2"}]}
                """);

    assertThat(TossPayloadMapper.cancelApprovalNo(node)).isEqualTo("TX-2");
  }

  @Test
  void noCancelsMeansNoApprovalNo() {
    var node = JsonMapper.shared().readTree("{\"paymentKey\":\"pk\"}");

    assertThat(TossPayloadMapper.cancelApprovalNo(node)).isNull();
  }
}
