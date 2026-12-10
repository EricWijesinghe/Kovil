package com.kovil.seller.api;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.seller.api.SellerNoticeDtos.SellerNotices;
import com.kovil.seller.internal.SellerNoticeService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Endpoint and role checks for /v1/seller/notices. */
@WebMvcTest(SellerNoticeController.class)
@Import(MethodSecurityConfig.class)
class SellerNoticeControllerTest {

  private static final String PATH = "/v1/seller/notices";

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerNoticeService service;

  @Test
  @WithMockUser(
      username = "42",
      authorities = {"ROLE_SELLER", "seller:store:read"})
  void sellerReadsNoticesWithThreshold() throws Exception {
    when(service.forSeller(42L)).thenReturn(new SellerNotices(List.of(), List.of(), 1, 3));

    mvc.perform(get(PATH))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.warningCount").value(1))
        .andExpect(jsonPath("$.exposureBlockThreshold").value(3))
        .andExpect(jsonPath("$.feeChanges").isEmpty());
  }

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"ROLE_CUSTOMER"})
  void customerIsForbiddenAndNeverReachesService() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
