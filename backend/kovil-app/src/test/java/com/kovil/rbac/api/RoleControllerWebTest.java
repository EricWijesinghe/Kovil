package com.kovil.rbac.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.rbac.RoleService;
import com.kovil.shared.security.Role;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RoleController.class)
@Import(MethodSecurityConfig.class)
class RoleControllerWebTest {

  private static final String JSON = "application/json";
  private static final UUID TARGET = UUID.fromString("0196e0a0-0000-7000-8000-000000000001");

  @Autowired private MockMvc mvc;
  @MockitoBean private RoleService service;

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_STAFF"})
  void callerWithoutRoleGrantIsForbidden() throws Exception {
    mvc.perform(
            post("/v1/admin/users/{id}/roles", TARGET)
                .with(csrf())
                .contentType(JSON)
                .content("{\"role\":\"CUSTOMER\"}"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "role:grant"})
  void adminGrantReturns204AndDelegates() throws Exception {
    mvc.perform(
            post("/v1/admin/users/{id}/roles", TARGET)
                .with(csrf())
                .contentType(JSON)
                .content("{\"role\":\"CUSTOMER\"}"))
        .andExpect(status().isNoContent());
    verify(service).grant(any(), eq(TARGET), eq(Role.CUSTOMER));
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "role:grant"})
  void adminReplaceReturns204AndDelegates() throws Exception {
    mvc.perform(
            put("/v1/admin/users/{id}/role", TARGET)
                .with(csrf())
                .contentType(JSON)
                .content("{\"role\":\"SELLER\"}"))
        .andExpect(status().isNoContent());
    verify(service).replace(any(), eq(TARGET), eq(Role.SELLER), eq(java.util.Optional.empty()));
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_STAFF"})
  void replaceWithoutRoleGrantIsForbidden() throws Exception {
    mvc.perform(
            put("/v1/admin/users/{id}/role", TARGET)
                .with(csrf())
                .contentType(JSON)
                .content("{\"role\":\"SELLER\"}"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "role:grant"})
  void adminRevokeReturns204AndDelegates() throws Exception {
    mvc.perform(delete("/v1/admin/users/{id}/roles/{role}", TARGET, "SELLER").with(csrf()))
        .andExpect(status().isNoContent());
    verify(service).revoke(any(), eq(TARGET), eq(Role.SELLER));
  }
}
