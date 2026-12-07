package com.kovil.supportassist.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class IntentClassifierTest {

  @Test
  void routesOrderAndShippingQuestionsToOrderStatus() {
    assertThat(IntentClassifier.isOrderStatus("내 주문 어디쯤 왔어요")).isTrue();
    assertThat(IntentClassifier.isOrderStatus("where is my order")).isTrue();
  }

  @Test
  void keepsGeneralQuestionsOutOfOrderStatus() {
    assertThat(IntentClassifier.isOrderStatus("how do I change my size")).isFalse();
  }
}
