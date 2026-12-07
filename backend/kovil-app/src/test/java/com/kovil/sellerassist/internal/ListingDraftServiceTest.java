package com.kovil.sellerassist.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.ai.api.AiGateway;
import com.kovil.sellerassist.api.SellerAssistDtos.ListingDraft;
import com.kovil.sellerassist.api.SellerAssistDtos.ListingDraftRequest;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.system.api.FeatureFlags;
import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class ListingDraftServiceTest {

  private static final Actor SELLER = new Actor(7L, EnumSet.of(Role.SELLER));

  @Test
  void draftsFourLocalesWithCategoryAndRedactedText() {
    ListingDraft draft =
        serviceWithFlag(true)
            .draft(
                SELLER,
                new ListingDraftRequest(
                    "Linen shirt",
                    "KOVIL",
                    "linen",
                    "beige",
                    "M",
                    "new",
                    List.of("front, call 010-1234-5678")));

    assertThat(draft.texts()).extracting("locale").containsExactly("ko", "en", "zh", "vi");
    assertThat(draft.texts().get(1).title()).isEqualTo("KOVIL Linen shirt");
    assertThat(draft.texts().get(1).description()).doesNotContain("010-1234");
    assertThat(draft.categoryCode()).isEqualTo("APPAREL_TOP");
    assertThat(draft.sizeChartTemplate()).isEqualTo("SIZE_TOP_KR");
    assertThat(draft.submittable()).isTrue();
  }

  @Test
  void policyFlagBlocksSubmitUntilSellerEdits() {
    ListingDraft draft = serviceWithFlag(true).draft(SELLER, request("replica watch"));

    assertThat(draft.submittable()).isFalse();
    assertThat(draft.policyFlags()).hasSize(1);
  }

  @Test
  void rejectsWhenFlagOff() {
    assertThatThrownBy(() -> serviceWithFlag(false).draft(SELLER, request("x")))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void rejectsBlankProductName() {
    assertThatThrownBy(() -> serviceWithFlag(true).draft(SELLER, request(" ")))
        .isInstanceOf(ApiException.class);
  }

  private static ListingDraftRequest request(String productName) {
    return new ListingDraftRequest(productName, null, null, null, null, null, List.of());
  }

  private static ListingDraftService serviceWithFlag(boolean enabled) {
    FeatureFlags flags = mock(FeatureFlags.class);
    when(flags.isEnabled(any(), any())).thenReturn(enabled);
    return new ListingDraftService(flags, new AiDraftWriter(disabledAi()));
  }

  private static AiGateway disabledAi() {
    return mock(AiGateway.class);
  }
}
