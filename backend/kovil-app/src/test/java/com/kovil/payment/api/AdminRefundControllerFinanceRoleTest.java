package com.kovil.payment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.payment.internal.PaymentRefundAdminService;
import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.rbac.MigrationSeeds;
import com.kovil.shared.security.Role;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** TG-B5 / A-18: 재무 (FINANCE) looks up refunds and resends the cancel certificate. */
@WebMvcTest(AdminRefundController.class)
@Import(MethodSecurityConfig.class)
class AdminRefundControllerFinanceRoleTest {

  @Autowired private MockMvc mvc;
  @MockitoBean private PaymentRefundAdminService refunds;

  /** Exactly the grants the migrations give {@code role}. */
  private static RequestPostProcessor as(Role role) {
    List<String> authorities = new ArrayList<>(MigrationSeeds.grants().get(role));
    authorities.add("ROLE_" + role.name());
    return user("7").authorities(authorities.stream().map(SimpleGrantedAuthority::new).toList());
  }

  @Test
  void financeLooksUpRefundsAndResendsCertificate() throws Exception {
    UUID orderId = UUID.randomUUID();
    UUID paymentId = UUID.randomUUID();
    mvc.perform(
            get("/v1/admin/refunds").param("orderId", orderId.toString()).with(as(Role.FINANCE)))
        .andExpect(status().isOk());
    verify(refunds).lookup(eq(orderId), anyBoolean());
    mvc.perform(
            post("/v1/admin/refunds/" + paymentId + "/resend-certificate")
                .with(as(Role.FINANCE))
                .with(csrf()))
        .andExpect(status().isAccepted());
    verify(refunds).resendCertificate(any(), eq(paymentId));
  }

  @Test
  void staffCannotResendCertificate() throws Exception {
    mvc.perform(
            post("/v1/admin/refunds/" + UUID.randomUUID() + "/resend-certificate")
                .with(as(Role.STAFF))
                .with(csrf()))
        .andExpect(status().isForbidden());
    verifyNoInteractions(refunds);
  }
}
