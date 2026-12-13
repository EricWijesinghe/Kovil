package com.kovil.returns.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.rbac.MigrationSeeds;
import com.kovil.returns.internal.DiscretionaryRefundService;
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

/** TG-B5 / A-16: 재무 (FINANCE) approves discretionary refunds; STAFF cannot. */
@WebMvcTest(AdminDiscretionaryRefundController.class)
@Import(MethodSecurityConfig.class)
class AdminDiscretionaryRefundFinanceRoleTest {

  @Autowired private MockMvc mvc;
  @MockitoBean private DiscretionaryRefundService discretionary;

  /** Exactly the grants the migrations give {@code role}. */
  private static RequestPostProcessor as(Role role) {
    List<String> authorities = new ArrayList<>(MigrationSeeds.grants().get(role));
    authorities.add("ROLE_" + role.name());
    return user("7").authorities(authorities.stream().map(SimpleGrantedAuthority::new).toList());
  }

  @Test
  void financeApprovesDiscretionaryRefunds() throws Exception {
    UUID id = UUID.randomUUID();
    mvc.perform(get("/v1/admin/discretionary-refunds").with(as(Role.FINANCE)))
        .andExpect(status().isOk());
    mvc.perform(
            post("/v1/admin/discretionary-refunds/" + id + "/approve")
                .with(as(Role.FINANCE))
                .with(csrf()))
        .andExpect(status().isOk());
    verify(discretionary).approve(eq(7L), eq(id), any());
  }

  @Test
  void staffCannotApprove() throws Exception {
    mvc.perform(
            post("/v1/admin/discretionary-refunds/" + UUID.randomUUID() + "/approve")
                .with(as(Role.STAFF))
                .with(csrf()))
        .andExpect(status().isForbidden());
    verifyNoInteractions(discretionary);
  }
}
