package com.kovil.catalog.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.catalog.api.CatalogDtos.ProductListPage;
import com.kovil.catalog.internal.CatalogQueryService;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CatalogController.class)
@WithMockUser
class CatalogControllerTest {

  @Autowired private MockMvc mvc;

  @MockitoBean private CatalogQueryService service;

  @Test
  void listReturnsPageEnvelope() throws Exception {
    when(service.list(any())).thenReturn(new ProductListPage(List.of(), null, null));

    mvc.perform(get("/v1/products").param("limit", "500"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items").isArray())
        .andExpect(jsonPath("$.nextCursor").doesNotExist());
  }

  @Test
  void unknownProductIsProblemNotFound() throws Exception {
    when(service.detail(any(UUID.class), any()))
        .thenThrow(new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found"));

    mvc.perform(get("/v1/products/" + UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"));
  }
}
