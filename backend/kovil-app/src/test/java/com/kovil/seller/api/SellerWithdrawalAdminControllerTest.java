package com.kovil.seller.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.seller.api.SellerWithdrawalDtos.WithdrawalView;
import com.kovil.seller.internal.SellerWithdrawalService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Admin processing endpoint for seller leave requests (S-35). */
@WebMvcTest(SellerWithdrawalAdminController.class)
@Import(MethodSecurityConfig.class)
class SellerWithdrawalAdminControllerTest {

  private static final UUID ID = UUID.fromString("0190f000-0000-7000-8000-000000000001");

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerWithdrawalService service;

  @Test
  @WithMockUser(
      username = "1",
      authorities = {"ROLE_ADMIN", "seller:withdrawal:process"})
  void adminCompletesARequest() throws Exception {
    when(service.complete(any(), any()))
        .thenReturn(WithdrawalView.filed("COMPLETED", Instant.EPOCH, 0, 0, 0));

    mvc.perform(post("/v1/admin/seller-withdrawals/" + ID + "/complete").with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("COMPLETED"));
  }

  @Test
  @WithMockUser(
      username = "42",
      authorities = {"ROLE_SELLER", "seller:withdrawal:request"})
  void sellerCannotCompleteItsOwnRequest() throws Exception {
    mvc.perform(post("/v1/admin/seller-withdrawals/" + ID + "/complete").with(csrf()))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
