package com.kovil.privacy.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.privacy.internal.PolicyService;
import com.kovil.privacy.internal.PolicyService.Audience;
import com.kovil.shared.web.ApiException;
import java.util.List;
import org.junit.jupiter.api.Test;

class LegalDocumentControllerTest {

  private final PolicyService policies = mock(PolicyService.class);
  private final LegalDocumentController controller = new LegalDocumentController(policies);

  @Test
  void audienceSelectsTheDocumentSet() {
    when(policies.current(Audience.SELLER)).thenReturn(List.of());

    assertThat(controller.current("Seller")).isEmpty();
    verify(policies).current(Audience.SELLER);
    assertThat(LegalDocumentController.audience("customer")).isEqualTo(Audience.CUSTOMER);
  }

  @Test
  void unknownAudienceIsRejected() {
    assertThatThrownBy(() -> controller.current("admin")).isInstanceOf(ApiException.class);
  }
}
