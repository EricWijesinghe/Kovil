package com.kovil.seller.api;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.seller.api.SellerDtos.KycDocumentLink;
import com.kovil.seller.internal.KycDocumentService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Role matrix for the KYC document link: DEVELOPER and ADMIN always, STAFF only with the
 * permission.
 */
@WebMvcTest(AdminSellerDocumentController.class)
@Import(MethodSecurityConfig.class)
class AdminSellerDocumentControllerTest {

  private static final UUID SELLER = UUID.fromString("0196a000-0000-7000-8000-00000000aa01");
  private static final String PATH = "/v1/admin/sellers/" + SELLER + "/kyc-documents/BUSINESS_REG";

  @Autowired private MockMvc mvc;
  @MockitoBean private KycDocumentService service;

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_DEVELOPER"})
  void developerViewsWithNoStoreAndPassesStepUpToken() throws Exception {
    when(service.viewForSeller(any(), eq(SELLER), eq("BUSINESS_REG"), eq("tok")))
        .thenReturn(link());

    mvc.perform(get(PATH).header("X-Step-Up-Token", "tok"))
        .andExpect(status().isOk())
        .andExpect(header().string("Cache-Control", containsString("no-store")));
    verify(service).viewForSeller(any(), eq(SELLER), eq("BUSINESS_REG"), eq("tok"));
  }

  @Test
  @WithMockUser(
      username = "3",
      authorities = {"ROLE_ADMIN"})
  void adminViews() throws Exception {
    when(service.viewForSeller(any(), any(), any(), any())).thenReturn(link());

    mvc.perform(get(PATH)).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(
      username = "4",
      authorities = {"ROLE_STAFF", "seller:kyc:read"})
  void staffWithPermissionViews() throws Exception {
    when(service.viewForSeller(any(), any(), any(), any())).thenReturn(link());

    mvc.perform(get(PATH)).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(
      username = "5",
      authorities = {"ROLE_STAFF"})
  void staffWithoutPermissionIsForbidden() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "6",
      authorities = {"ROLE_SELLER", "seller:kyc:read"})
  void sellerIsForbiddenEvenWithPermission() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"ROLE_CUSTOMER"})
  void customerIsForbidden() throws Exception {
    mvc.perform(get(PATH)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  private static KycDocumentLink link() {
    return new KycDocumentLink(
        "BUSINESS_REG", "https://s3.example/signed", Instant.parse("2026-12-10T03:05:00Z"));
  }
}
