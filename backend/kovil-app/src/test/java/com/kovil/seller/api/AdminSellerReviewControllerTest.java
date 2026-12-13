package com.kovil.seller.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.seller.internal.SellerDocumentReviewService;
import com.kovil.seller.internal.SellerService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Approve and reject are gated by seller:kyc:review, not by the STAFF role alone. */
@WebMvcTest(AdminSellerController.class)
@Import(MethodSecurityConfig.class)
class AdminSellerReviewControllerTest {

  private static final UUID APP = UUID.fromString("018f0000-0000-7000-8000-000000000004");
  private static final String APPROVE = "/v1/admin/seller-applications/" + APP + "/approve";
  private static final String REJECT = "/v1/admin/seller-applications/" + APP + "/reject";

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerService service;
  @MockitoBean private SellerDocumentReviewService documentReview;

  @Test
  @WithMockUser(
      username = "5",
      authorities = {"ROLE_STAFF"})
  void staffWithoutKycReviewCannotApprove() throws Exception {
    mvc.perform(post(APPROVE).with(csrf())).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "5",
      authorities = {"ROLE_STAFF"})
  void staffWithoutKycReviewCannotReject() throws Exception {
    mvc.perform(
            post(REJECT).with(csrf()).contentType("application/json").content("{\"reason\":\"x\"}"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "9",
      authorities = {"ROLE_STAFF", "seller:kyc:review"})
  void reviewerApprovesWithTheirOwnId() throws Exception {
    when(service.approve(any(), anyLong()))
        .thenReturn(
            new ApplicationView(APP, "APPROVED", null, Instant.EPOCH, Instant.EPOCH, List.of()));

    mvc.perform(post(APPROVE).with(csrf())).andExpect(status().isOk());
    verify(service).approve(APP, 9L);
  }

  @Test
  @WithMockUser(
      username = "9",
      authorities = {"ROLE_STAFF", "seller:kyc:review"})
  void reviewerRejectsWithReason() throws Exception {
    when(service.reject(any(), anyLong(), any()))
        .thenReturn(
            new ApplicationView(
                APP, "REJECTED", "missing", Instant.EPOCH, Instant.EPOCH, List.of()));

    mvc.perform(
            post(REJECT)
                .with(csrf())
                .contentType("application/json")
                .content("{\"reason\":\"missing\"}"))
        .andExpect(status().isOk());
    verify(service).reject(APP, 9L, "missing");
  }
}
