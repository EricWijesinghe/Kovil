package com.kovil.returns.api;

import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.rbac.SellerAccess;
import com.kovil.rbac.SellerAccessStubs;
import com.kovil.rbac.SellerStaffRole;
import com.kovil.rbac.api.SellerAccessGuard;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** S-04: returns (claims) need seller:orders:write; staff act for their store. */
@WebMvcTest(SellerReturnsController.class)
@Import({MethodSecurityConfig.class, SellerAccessGuard.class})
class SellerReturnsStaffAccessTest {

  private static final long STORE = 55L;
  private static final long STAFF = 77L;

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerAccess access;
  @MockitoBean private com.kovil.returns.internal.SellerReturnService service;

  @Test
  void ordersStaffListsAndApprovesTheStoresReturns() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.ORDERS_CS);
    UUID id = UUID.randomUUID();

    mvc.perform(get("/v1/seller/returns").with(as(STAFF))).andExpect(status().isOk());
    mvc.perform(post("/v1/seller/returns/" + id + "/approve").with(as(STAFF)).with(csrf()))
        .andExpect(status().isOk());

    verify(service).list(org.mockito.ArgumentMatchers.eq(STORE), isNull());
    verify(service).approve(STORE, id);
  }

  @Test
  void productsStaffIsForbidden() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.PRODUCTS);

    mvc.perform(get("/v1/seller/returns").with(as(STAFF))).andExpect(status().isForbidden());
    mvc.perform(
            post("/v1/seller/returns/" + UUID.randomUUID() + "/approve")
                .with(as(STAFF))
                .with(csrf()))
        .andExpect(status().isForbidden());

    verifyNoInteractions(service);
  }

  private static RequestPostProcessor as(long id, String... authorities) {
    return user(String.valueOf(id)).authorities(AuthorityUtils.createAuthorityList(authorities));
  }
}
