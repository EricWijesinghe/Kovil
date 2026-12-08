package com.kovil.payment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.payment.internal.PaymentExceptionService;
import com.kovil.rbac.MethodSecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Permission matrix for the VA list and exception queue: read needs finance:payment:read, refund
 * needs finance:payment:refund on top of that. A read-only finance user cannot refund.
 */
@WebMvcTest(AdminPaymentController.class)
@Import(MethodSecurityConfig.class)
class AdminPaymentControllerRoleMatrixTest {

  private static final String BASE = "/v1/admin/payments";
  private static final String EXCEPTION = "0190a000-0000-7000-8000-000000000010";
  private static final String REFUND_BODY = "{\"reason\":\"overpaid\"}";

  @Autowired private MockMvc mvc;
  @MockitoBean private PaymentExceptionService service;

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "finance:payment:read"})
  void readOnlyFinanceListsVirtualAccountsAndExceptions() throws Exception {
    mvc.perform(get(BASE + "/virtual-accounts").param("status", "WAITING_FOR_DEPOSIT"))
        .andExpect(status().isOk());
    mvc.perform(get(BASE + "/exceptions")).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "finance:payment:read"})
  void readOnlyFinanceCannotRefund() throws Exception {
    mvc.perform(
            post(BASE + "/exceptions/" + EXCEPTION + "/refund")
                .with(csrf())
                .contentType("application/json")
                .content(REFUND_BODY))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "finance:payment:read", "finance:payment:refund"})
  void financeRefundsExceptionWithStepUp() throws Exception {
    mvc.perform(
            post(BASE + "/exceptions/" + EXCEPTION + "/refund")
                .with(csrf())
                .header("X-Step-Up-Token", "fresh")
                .contentType("application/json")
                .content(REFUND_BODY))
        .andExpect(status().isAccepted());
    verify(service).refund(any(), any(), any(), any());
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN"})
  void adminWithoutFinanceAuthorityIsForbidden() throws Exception {
    mvc.perform(get(BASE + "/exceptions")).andExpect(status().isForbidden());
    mvc.perform(get(BASE + "/virtual-accounts")).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "6",
      authorities = {"ROLE_CUSTOMER"})
  void customerIsForbiddenFromRefund() throws Exception {
    mvc.perform(
            post(BASE + "/exceptions/" + EXCEPTION + "/refund")
                .with(csrf())
                .contentType("application/json")
                .content(REFUND_BODY))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
