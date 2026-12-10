package com.kovil.user.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.shared.web.CursorPage;
import com.kovil.user.api.UserLookupDtos.UserSearchHit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Role matrix for the admin user list, support search and support view. */
@WebMvcTest(AdminUserController.class)
@Import(MethodSecurityConfig.class)
class AdminUserLookupControllerTest {

  private static final String SEARCH = "/v1/admin/users/search";
  private static final String VIEW =
      "/v1/admin/users/"
          + UUID.fromString("0196a000-0000-7000-8000-00000000dd01")
          + "/support-view";

  @Autowired private MockMvc mvc;
  @MockitoBean private UserAccounts accounts;
  @MockitoBean private PiiRevealService piiReveal;
  @MockitoBean private UserLookupService lookup;

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN"})
  void adminListsConsoleAccounts() throws Exception {
    when(lookup.staffAccounts(any(), any(), any(Integer.class)))
        .thenReturn(new CursorPage<>(List.of(), null));

    mvc.perform(get("/v1/admin/users")).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(
      username = "3",
      authorities = {"ROLE_STAFF", "admin:support:read"})
  void staffCannotListAdminAccounts() throws Exception {
    mvc.perform(get("/v1/admin/users")).andExpect(status().isForbidden());
    verifyNoInteractions(lookup);
  }

  @Test
  @WithMockUser(
      username = "4",
      authorities = {"ROLE_STAFF", "admin:support:read"})
  void staffWithSupportPermissionSearches() throws Exception {
    when(lookup.search(any(), any(), any(), any(Integer.class)))
        .thenReturn(
            new CursorPage<>(
                List.of(
                    new UserSearchHit(
                        UUID.randomUUID(), "M** T***", "****5678", null, null, 0, null)),
                null));

    mvc.perform(get(SEARCH).param("q", "mia")).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(
      username = "5",
      authorities = {"ROLE_STAFF"})
  void staffWithoutSupportPermissionIsForbidden() throws Exception {
    mvc.perform(get(SEARCH).param("q", "mia")).andExpect(status().isForbidden());
    mvc.perform(get(VIEW)).andExpect(status().isForbidden());
    verifyNoInteractions(lookup);
  }

  @Test
  @WithMockUser(
      username = "6",
      authorities = {"ROLE_CUSTOMER", "admin:support:read"})
  void customerIsForbiddenEvenWithThePermission() throws Exception {
    mvc.perform(get(SEARCH).param("q", "mia")).andExpect(status().isForbidden());
    verifyNoInteractions(lookup);
  }
}
