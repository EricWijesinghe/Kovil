package com.kovil.seller.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.seller.api.SellerTermsDtos.TermsConsentView;
import com.kovil.seller.internal.SellerTermsService;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** HTTP contract for /v1/seller/terms/consent. Applicants (no seller grant) are allowed. */
@WebMvcTest(SellerTermsController.class)
class SellerTermsControllerTest {

  private static final String PATH = "/v1/seller/terms/consent";
  private static final String VERSION = "2026-12-seller-v1";
  private static final String BODY =
      "{\"termsVersion\":\"" + VERSION + "\",\"requiredAccepted\":true,\"marketingOptIn\":true}";

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerTermsService service;

  @Test
  @WithMockUser(
      username = "9",
      authorities = {"ROLE_CUSTOMER"})
  void applicantWithoutConsentSeesNotAccepted() throws Exception {
    when(service.get(9L)).thenReturn(new TermsConsentView(VERSION, false));

    mvc.perform(get(PATH))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.termsVersion").value(VERSION))
        .andExpect(jsonPath("$.accepted").value(false));
  }

  @Test
  @WithMockUser(
      username = "9",
      authorities = {"ROLE_CUSTOMER"})
  void acceptReturnsNoContent() throws Exception {
    mvc.perform(post(PATH).with(csrf()).contentType("application/json").content(BODY))
        .andExpect(status().isNoContent());

    verify(service)
        .accept(
            eq(9L),
            argThat(
                d ->
                    VERSION.equals(d.termsVersion())
                        && d.requiredAccepted()
                        && d.marketingOptIn()));
  }

  @Test
  @WithMockUser(
      username = "9",
      authorities = {"ROLE_CUSTOMER"})
  void rejectedConsentIsProblemJson400() throws Exception {
    doThrow(new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "not accepted"))
        .when(service)
        .accept(eq(9L), any());

    mvc.perform(
            post(PATH)
                .with(csrf())
                .contentType("application/json")
                .content("{\"termsVersion\":\"2020-01\",\"requiredAccepted\":false}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
  }
}
