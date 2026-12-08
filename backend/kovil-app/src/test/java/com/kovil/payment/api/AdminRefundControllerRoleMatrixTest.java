package com.kovil.payment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.payment.internal.PaymentRefundAdminService;
import com.kovil.rbac.MethodSecurityConfig;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Finance only: refund lookup and certificate resend need finance:refund:read. */
@WebMvcTest(AdminRefundController.class)
@Import(MethodSecurityConfig.class)
class AdminRefundControllerRoleMatrixTest {

  private static final String LOOKUP = "/v1/admin/refunds";
  private static final String ORDER = "0190a000-0000-7000-8000-000000000002";
  private static final String PAYMENT = "0190a000-0000-7000-8000-000000000001";

  @Autowired private MockMvc mvc;
  @MockitoBean private PaymentRefundAdminService service;

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "finance:refund:read"})
  void financeLooksUpOverseasRefunds() throws Exception {
    mvc.perform(get(LOOKUP).param("orderId", ORDER).param("overseasOnly", "true"))
        .andExpect(status().isOk());
    verify(service).lookup(eq(UUID.fromString(ORDER)), eq(true));
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "finance:refund:read"})
  void financeResendsCertificate() throws Exception {
    mvc.perform(post(LOOKUP + "/" + PAYMENT + "/resend-certificate").with(csrf()))
        .andExpect(status().isAccepted());
    verify(service).resendCertificate(any(), eq(UUID.fromString(PAYMENT)));
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN"})
  void adminWithoutFinanceAuthorityIsForbidden() throws Exception {
    mvc.perform(get(LOOKUP).param("orderId", ORDER)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "5",
      authorities = {"ROLE_SELLER"})
  void sellerIsForbiddenFromResend() throws Exception {
    mvc.perform(post(LOOKUP + "/" + PAYMENT + "/resend-certificate").with(csrf()))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "6",
      authorities = {"ROLE_CUSTOMER"})
  void customerIsForbiddenFromLookup() throws Exception {
    mvc.perform(get(LOOKUP).param("orderId", ORDER)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
