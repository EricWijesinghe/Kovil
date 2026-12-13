package com.kovil.catalog.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.catalog.internal.ProductSellerService;
import com.kovil.rbac.SellerAccess;
import com.kovil.rbac.api.SellerAccessGuard;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Seller S-15 write endpoints: each call reaches the service for the caller and the path product.
 */
@WebMvcTest(SellerProductController.class)
@WithMockUser(
    username = "55",
    authorities = {"ROLE_SELLER", CatalogPermissions.PRODUCT_WRITE})
@Import(SellerAccessGuard.class)
class SellerProductWriteControllerTest {

  private static final long SELLER = 55L;

  @Autowired private MockMvc mvc;

  @MockitoBean private ProductSellerService service;
  @MockitoBean private SellerAccess access;

  @Test
  void patchPriceRoutesToTheCallersProduct() throws Exception {
    UUID id = UUID.randomUUID();

    mvc.perform(
            patch("/v1/seller/products/" + id + "/price")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"priceKrw\":64400}"))
        .andExpect(status().isOk());

    verify(service).updatePrice(eq(SELLER), eq(id), any());
  }

  @Test
  void patchStockRoutesToTheCallersProduct() throws Exception {
    UUID id = UUID.randomUUID();

    mvc.perform(
            patch("/v1/seller/products/" + id + "/stock")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"variants\":[{\"id\":\"" + UUID.randomUUID() + "\",\"stock\":7}]}"))
        .andExpect(status().isOk());

    verify(service).updateStock(eq(SELLER), eq(id), any());
  }

  @Test
  void stopAndResumeSaleRouteToTheService() throws Exception {
    UUID id = UUID.randomUUID();

    mvc.perform(post("/v1/seller/products/" + id + "/stop-sale").with(csrf()))
        .andExpect(status().isOk());
    mvc.perform(post("/v1/seller/products/" + id + "/resume-sale").with(csrf()))
        .andExpect(status().isOk());

    verify(service).stopSale(SELLER, id);
    verify(service).resumeSale(SELLER, id);
  }
}
