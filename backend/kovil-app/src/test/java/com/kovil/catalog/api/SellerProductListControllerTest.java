package com.kovil.catalog.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.catalog.internal.ProductSellerService;
import com.kovil.rbac.SellerAccess;
import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.shared.web.CursorPage;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Seller product list status filter and per-status counts (list tabs). */
@WebMvcTest(SellerProductController.class)
@WithMockUser(
    username = "55",
    authorities = {"ROLE_SELLER", CatalogPermissions.PRODUCT_WRITE})
@Import(SellerAccessGuard.class)
class SellerProductListControllerTest {

  private static final long SELLER = 55L;

  @Autowired private MockMvc mvc;

  @MockitoBean private ProductSellerService service;
  @MockitoBean private SellerAccess access;

  @Test
  void listPassesTheStatusFilterToTheService() throws Exception {
    when(service.list(eq(SELLER), eq("PAUSED"), isNull(), eq(20)))
        .thenReturn(new CursorPage<>(List.of(), null));

    mvc.perform(get("/v1/seller/products").param("status", "PAUSED")).andExpect(status().isOk());

    verify(service).list(eq(SELLER), eq("PAUSED"), isNull(), eq(20));
  }

  @Test
  void listWithoutStatusReadsEveryStatus() throws Exception {
    when(service.list(eq(SELLER), isNull(), isNull(), eq(20)))
        .thenReturn(new CursorPage<>(List.of(), null));

    mvc.perform(get("/v1/seller/products")).andExpect(status().isOk());

    verify(service).list(eq(SELLER), isNull(), isNull(), eq(20));
  }

  @Test
  void statusCountsReturnsTheCallersCountsPerStatus() throws Exception {
    when(service.statusCounts(SELLER)).thenReturn(Map.of("LIVE", 44L, "PAUSED", 1L));

    mvc.perform(get("/v1/seller/products/status-counts"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.LIVE").value(44))
        .andExpect(jsonPath("$.PAUSED").value(1));

    verify(service).statusCounts(eq(SELLER));
  }
}
