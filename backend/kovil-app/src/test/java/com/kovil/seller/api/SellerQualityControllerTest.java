package com.kovil.seller.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.seller.api.SellerDtos.SellerQualityMetrics;
import com.kovil.seller.internal.SellerService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** The seller's own 30-day sold-out rate, shown on the PC sold-out cancel panel (s-soldout). */
@WebMvcTest(SellerQualityController.class)
@Import(MethodSecurityConfig.class)
class SellerQualityControllerTest {

  private static final String PATH = "/v1/seller/quality";

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerService service;

  @Test
  @WithMockUser(
      username = "42",
      authorities = {"ROLE_SELLER", SellerPermissions.PROFILE_READ})
  void sellerReadsOwnSoldOutRate() throws Exception {
    when(service.qualityMetricsForUser(42L))
        .thenReturn(
            new SellerQualityMetrics(3.1, 10.0, 1, 32, 0.0, 0, null, 0, 0, 0, 3, null, List.of()));

    mvc.perform(get(PATH))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.soldOutRatePercent").value(3.1))
        .andExpect(jsonPath("$.soldOutLimitPercent").value(10.0));
  }

  @Test
  @WithMockUser(username = "42", authorities = "ROLE_CUSTOMER")
  void nonSellerIsForbidden() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isForbidden());
  }
}
