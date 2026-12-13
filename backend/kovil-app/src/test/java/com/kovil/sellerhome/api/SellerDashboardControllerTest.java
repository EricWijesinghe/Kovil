package com.kovil.sellerhome.api;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.sellerhome.internal.SellerDashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Endpoint and role checks for /v1/seller/dashboard/summary. */
@WebMvcTest(SellerDashboardController.class)
@Import(MethodSecurityConfig.class)
class SellerDashboardControllerTest {

  private static final String PATH = "/v1/seller/dashboard/summary";

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerDashboardService service;

  @Test
  @WithMockUser(
      username = "42",
      authorities = {"ROLE_SELLER", "seller:order:read"})
  void sellerReadsOwnCounts() throws Exception {
    when(service.summary(42L)).thenReturn(new SellerDashboardSummary(7, 10, 5, 1, 2, 4, 3));

    mvc.perform(get(PATH))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.newOrders").value(7))
        .andExpect(jsonPath("$.shipDue").value(10))
        .andExpect(jsonPath("$.invoiceMissing").value(5))
        .andExpect(jsonPath("$.cancelRequests").value(1))
        .andExpect(jsonPath("$.claims").value(2))
        .andExpect(jsonPath("$.chatAwaitingReply").value(4))
        .andExpect(jsonPath("$.deletedProducts").value(3));
  }

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"ROLE_CUSTOMER"})
  void customerIsForbiddenAndNeverReachesService() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
