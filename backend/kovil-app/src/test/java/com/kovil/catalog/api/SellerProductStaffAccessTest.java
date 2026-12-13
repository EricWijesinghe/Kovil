package com.kovil.catalog.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.catalog.internal.ProductSellerService;
import com.kovil.catalog.internal.ProductTranslationSellerService;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** S-04: products and translations need seller:products:write; staff act for their store. */
@WebMvcTest({SellerProductController.class, SellerTranslationController.class})
@Import({MethodSecurityConfig.class, SellerAccessGuard.class})
class SellerProductStaffAccessTest {

  private static final long STORE = 55L;
  private static final long STAFF = 77L;

  @Autowired private MockMvc mvc;
  @MockitoBean private ProductSellerService service;
  @MockitoBean private ProductTranslationSellerService translations;
  @MockitoBean private SellerAccess access;

  @Test
  void productsStaffEditsTheStoresProducts() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.PRODUCTS);
    UUID id = UUID.randomUUID();

    mvc.perform(get("/v1/seller/products/status-counts").with(as(STAFF)))
        .andExpect(status().isOk());
    mvc.perform(
            patch("/v1/seller/products/" + id + "/price")
                .with(as(STAFF))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"priceKrw\":64400}"))
        .andExpect(status().isOk());
    mvc.perform(post("/v1/seller/products/" + id + "/stop-sale").with(as(STAFF)).with(csrf()))
        .andExpect(status().isOk());

    verify(service).statusCounts(STORE);
    verify(service).updatePrice(eq(STORE), eq(id), any());
    verify(service).stopSale(STORE, id);
  }

  @Test
  void ordersStaffCannotTouchProductsOrTranslations() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.ORDERS_CS);
    UUID id = UUID.randomUUID();

    mvc.perform(get("/v1/seller/products").with(as(STAFF))).andExpect(status().isForbidden());
    mvc.perform(post("/v1/seller/products/" + id + "/stop-sale").with(as(STAFF)).with(csrf()))
        .andExpect(status().isForbidden());
    mvc.perform(get("/v1/seller/products/" + id + "/translations/en").with(as(STAFF)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(service, translations);
  }

  @Test
  void customerIsForbidden() throws Exception {
    SellerAccessStubs.none(access, STAFF);

    mvc.perform(get("/v1/seller/products").with(as(STAFF, "ROLE_CUSTOMER")))
        .andExpect(status().isForbidden());

    verifyNoInteractions(service);
  }

  private static RequestPostProcessor as(long id, String... authorities) {
    return user(String.valueOf(id)).authorities(AuthorityUtils.createAuthorityList(authorities));
  }
}
