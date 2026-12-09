package com.kovil.seller.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.seller.api.SellerWithdrawalDtos.WithdrawalView;
import com.kovil.seller.internal.SellerWithdrawalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Endpoint and role checks for /v1/seller/withdrawal. */
@WebMvcTest(SellerWithdrawalController.class)
@Import(MethodSecurityConfig.class)
class SellerWithdrawalControllerTest {

  private static final String PATH = "/v1/seller/withdrawal";

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerWithdrawalService service;

  @Test
  @WithMockUser(
      username = "42",
      authorities = {"ROLE_SELLER", "seller:withdrawal:request"})
  void sellerReadsActiveStatusWithOpenCounts() throws Exception {
    when(service.status(42L)).thenReturn(WithdrawalView.active(0, 0, 0));

    mvc.perform(get(PATH))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("ACTIVE"))
        .andExpect(jsonPath("$.canRequest").value(true));
  }

  @Test
  @WithMockUser(
      username = "42",
      authorities = {"ROLE_SELLER", "seller:withdrawal:request"})
  void sellerRequestCreatesWithdrawal() throws Exception {
    when(service.request(any()))
        .thenReturn(WithdrawalView.filed("REQUESTED", java.time.Instant.EPOCH, 0, 0, 0));

    mvc.perform(post(PATH).with(csrf()))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("REQUESTED"));
    verify(service).request(any());
  }

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"ROLE_CUSTOMER"})
  void customerIsForbiddenAndNeverReachesService() throws Exception {
    mvc.perform(post(PATH).with(csrf())).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
