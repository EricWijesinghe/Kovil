package com.kovil.audit.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.audit.AuditService;
import com.kovil.rbac.MethodSecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Role matrix for GET /v1/admin/audit-logs: ADMIN and DEVELOPER read, everyone else is refused. */
@WebMvcTest(AuditController.class)
@Import(MethodSecurityConfig.class)
class AuditControllerRoleMatrixTest {

  private static final String PATH = "/v1/admin/audit-logs";

  @Autowired private MockMvc mvc;
  @MockitoBean private AuditService service;

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "audit:read"})
  void adminReads() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isOk());
    verify(service).query(any(), any(), eq(50));
  }

  @Test
  @WithMockUser(
      username = "3",
      authorities = {"ROLE_DEVELOPER", "audit:read"})
  void developerReadsFullPage() throws Exception {
    mvc.perform(get(PATH).param("limit", "100")).andExpect(status().isOk());
    verify(service).query(any(), any(), eq(100));
  }

  @Test
  @WithMockUser(
      username = "4",
      authorities = {"ROLE_STAFF"})
  void staffIsForbidden() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "5",
      authorities = {"ROLE_SELLER"})
  void sellerIsForbidden() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "6",
      authorities = {"ROLE_CUSTOMER"})
  void customerIsForbidden() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
