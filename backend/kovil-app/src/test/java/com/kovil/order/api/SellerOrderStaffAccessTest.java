package com.kovil.order.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.order.internal.SellerOrderService;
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

/** S-04: seller orders admit the owner and staff with seller:orders:write, acting for the store. */
@WebMvcTest(SellerOrderController.class)
@Import({MethodSecurityConfig.class, SellerAccessGuard.class})
class SellerOrderStaffAccessTest {

  private static final long STORE = 55L;
  private static final long STAFF = 77L;

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerOrderService service;
  @MockitoBean private SellerAccess access;

  @Test
  void ownerActsForOwnStore() throws Exception {
    mvc.perform(get("/v1/seller/orders").with(as(STORE, "ROLE_SELLER", "seller:order:read")))
        .andExpect(status().isOk());

    verify(service).list(eq(STORE), isNull(), isNull());
  }

  @Test
  void ordersStaffReadsAndWritesTheStoresOrders() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.ORDERS_CS);
    UUID id = UUID.randomUUID();

    mvc.perform(get("/v1/seller/orders").with(as(STAFF))).andExpect(status().isOk());
    mvc.perform(post("/v1/seller/orders/" + id + "/preparing").with(as(STAFF)).with(csrf()))
        .andExpect(status().isOk());
    mvc.perform(
            post("/v1/seller/orders/cancel-requests/" + id + "/approve")
                .with(as(STAFF))
                .with(csrf()))
        .andExpect(status().isNoContent());

    verify(service).list(eq(STORE), isNull(), isNull());
    verify(service).markPreparing(STORE, id);
    verify(service).approveCancelRequest(STORE, id);
  }

  @Test
  void productsStaffIsForbidden() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.PRODUCTS);

    mvc.perform(get("/v1/seller/orders").with(as(STAFF))).andExpect(status().isForbidden());
    mvc.perform(
            post("/v1/seller/orders/" + UUID.randomUUID() + "/preparing")
                .with(as(STAFF))
                .with(csrf()))
        .andExpect(status().isForbidden());

    verifyNoInteractions(service);
  }

  @Test
  void customerIsForbidden() throws Exception {
    SellerAccessStubs.none(access, STAFF);

    mvc.perform(get("/v1/seller/orders").with(as(STAFF, "ROLE_CUSTOMER")))
        .andExpect(status().isForbidden());

    verifyNoInteractions(service);
  }

  @Test
  void shippingLabelsNeedTheOrdersPermissionToo() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.ORDERS_CS);

    mvc.perform(get("/v1/seller/orders/shipping-labels.csv").with(as(STAFF)))
        .andExpect(status().isOk());

    verify(service).shippingLabelsCsv(STORE);
  }

  private static RequestPostProcessor as(long id, String... authorities) {
    return user(String.valueOf(id)).authorities(AuthorityUtils.createAuthorityList(authorities));
  }
}
