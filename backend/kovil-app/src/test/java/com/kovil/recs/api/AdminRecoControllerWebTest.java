package com.kovil.recs.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.recs.api.RecsDtos.RecoWeightsDto;
import com.kovil.recs.internal.RecoWeightsService;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** reco:manage gates GET and PUT /v1/admin/reco/weights; bad bodies are 400. */
@WebMvcTest(AdminRecoController.class)
@Import(MethodSecurityConfig.class)
class AdminRecoControllerWebTest {

  private static final String WEIGHTS = "/v1/admin/reco/weights";
  private static final String VALID =
      """
      {"preference":0.4,"season":0.2,"recency":0.2,"popularity":0.2,"exploreEvery":5,"newExposureDays":7}
      """;

  @Autowired private MockMvc mvc;
  @MockitoBean private RecoWeightsService service;

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "reco:manage"})
  void managerReadsCurrentWeights() throws Exception {
    when(service.current()).thenReturn(new RecoWeightsDto(0.4, 0.2, 0.2, 0.2, 5, 7));

    mvc.perform(get(WEIGHTS))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.exploreEvery").value(5))
        .andExpect(jsonPath("$.preference").value(0.4));
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "reco:manage"})
  void managerSavesValidWeights() throws Exception {
    when(service.update(any(), any())).thenReturn(new RecoWeightsDto(0.4, 0.2, 0.2, 0.2, 5, 7));

    mvc.perform(put(WEIGHTS).with(csrf()).contentType("application/json").content(VALID))
        .andExpect(status().isOk());
    verify(service).update(any(), eq(new RecoWeightsDto(0.4, 0.2, 0.2, 0.2, 5, 7)));
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "reco:manage"})
  void weightsThatDoNotSumToOneAreBadRequest() throws Exception {
    when(service.update(any(), any()))
        .thenThrow(
            new ApiException(
                HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "weights must sum to 1"));

    mvc.perform(
            put(WEIGHTS)
                .with(csrf())
                .contentType("application/json")
                .content(VALID.replace("0.4", "0.9")))
        .andExpect(status().isBadRequest());
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN", "reco:manage"})
  void malformedBodyIsBadRequestBeforeService() throws Exception {
    mvc.perform(
            put(WEIGHTS).with(csrf()).contentType("application/json").content("{\"preference\":"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "2",
      authorities = {"ROLE_ADMIN"})
  void adminWithoutRecoManageIsForbidden() throws Exception {
    mvc.perform(get(WEIGHTS)).andExpect(status().isForbidden());
    mvc.perform(put(WEIGHTS).with(csrf()).contentType("application/json").content(VALID))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }

  @Test
  @WithMockUser(
      username = "6",
      authorities = {"ROLE_CUSTOMER"})
  void customerIsForbidden() throws Exception {
    mvc.perform(get(WEIGHTS)).andExpect(status().isForbidden());
    verifyNoInteractions(service);
  }
}
