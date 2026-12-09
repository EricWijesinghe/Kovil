package com.kovil.seller.internal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class SellerDraftValidatorTest {

  @Test
  void missingBusinessTypeIsRejectedAsValidationNotNullPointer() {
    ApplicationDraft draft = new ApplicationDraft(null, null, null, null, null, null, null);

    assertThatThrownBy(() -> SellerDraftValidator.validate(draft)).isInstanceOf(ApiException.class);
  }
}
