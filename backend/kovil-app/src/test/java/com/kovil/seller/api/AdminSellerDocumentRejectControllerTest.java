package com.kovil.seller.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.seller.api.SellerDtos.AdminApplicationView;
import com.kovil.seller.api.SellerDtos.ApplicationDocument;
import com.kovil.seller.api.SellerDtos.KycSummary;
import com.kovil.seller.internal.SellerDocumentReviewService;
import com.kovil.seller.internal.SellerService;
import com.kovil.shared.security.Actor;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** A-02 per-document rejection: KYC_REVIEW only, reason passed through, documents in the view. */
@WebMvcTest(AdminSellerController.class)
@Import(MethodSecurityConfig.class)
class AdminSellerDocumentRejectControllerTest {

  private static final UUID APP = UUID.fromString("0190a1b2-0000-7000-8000-000000000001");
  private static final String PATH =
      "/v1/admin/seller-applications/" + APP + "/documents/SALES_REG/reject";
  private static final String BODY = "{\"reason\":\"상호가 달라요\"}";

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerService service;
  @MockitoBean private SellerDocumentReviewService documentReview;

  @Test
  @WithMockUser(
      username = "9",
      authorities = {"ROLE_ADMIN", SellerPermissions.KYC_REVIEW})
  void reviewerRejectsOneDocument() throws Exception {
    AdminApplicationView view =
        new AdminApplicationView(
            APP,
            "디어민",
            "REJECTED",
            "상호가 달라요",
            Instant.EPOCH,
            Instant.EPOCH,
            new KycSummary("L0", "214-86-•••••", null, List.of()),
            List.of(new ApplicationDocument("SALES_REG", "REJECTED", "상호가 달라요")));
    when(documentReview.reject(any(Actor.class), eq(APP), eq("SALES_REG"), eq("상호가 달라요")))
        .thenReturn(view);

    mvc.perform(post(PATH).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("REJECTED"))
        .andExpect(jsonPath("$.documents[0].docType").value("SALES_REG"))
        .andExpect(jsonPath("$.documents[0].status").value("REJECTED"))
        .andExpect(jsonPath("$.documents[0].reason").value("상호가 달라요"));
  }

  @Test
  @WithMockUser(
      username = "9",
      authorities = {"ROLE_STAFF", SellerPermissions.KYC_READ})
  void staffWithoutReviewAuthorityIsForbidden() throws Exception {
    mvc.perform(post(PATH).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isForbidden());
    verify(documentReview, never()).reject(any(), any(), any(), any());
  }

  @Test
  @WithMockUser(username = "9", authorities = "ROLE_CUSTOMER")
  void customerIsForbidden() throws Exception {
    mvc.perform(post(PATH).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isForbidden());
    verify(documentReview, never()).reject(any(), any(), any(), any());
  }
}
