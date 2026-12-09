package com.kovil.survey.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.survey.api.SurveyDtos.StyleSurveyStatus;
import com.kovil.survey.api.SurveyDtos.SubmitResult;
import com.kovil.survey.internal.SurveyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Contract for the style survey endpoints: status codes, body shape and authority gating. */
@WebMvcTest(StyleSurveyController.class)
@Import(MethodSecurityConfig.class)
class StyleSurveyControllerWebTest {

  private static final String JSON = "application/json";
  private static final String VALID =
      "{\"styles\":[\"minimal\",\"lovely\"],\"categories\":[\"outer\"],"
          + "\"sizeSystem\":\"US\",\"size\":\"4-6\",\"budgetMinKrw\":30000,\"budgetMaxKrw\":90000}";

  @Autowired private MockMvc mvc;
  @MockitoBean private SurveyService surveys;
  @MockitoBean private RateLimiter limiter;

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"survey:use"})
  void firstSubmitReturnsCouponIssuedTrue() throws Exception {
    when(surveys.submit(eq(7L), any())).thenReturn(new SubmitResult(true));

    mvc.perform(post("/v1/me/style-survey").with(csrf()).contentType(JSON).content(VALID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.couponIssued").value(true));
  }

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"survey:use"})
  void invalidSubmitIsRejectedWithValidationError() throws Exception {
    when(surveys.submit(eq(7L), any()))
        .thenThrow(
            new ApiException(
                HttpStatus.UNPROCESSABLE_CONTENT,
                ErrorCode.VALIDATION_FAILED,
                "styles must hold 2 to 6 choices"));

    mvc.perform(
            post("/v1/me/style-survey")
                .with(csrf())
                .contentType(JSON)
                .content("{\"styles\":[\"minimal\"]}"))
        .andExpect(status().is(422));
  }

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"survey:use"})
  void statusReturnsCompletedFalseBeforeSubmit() throws Exception {
    when(surveys.status(7L)).thenReturn(new StyleSurveyStatus(false, null, false));

    mvc.perform(get("/v1/me/style-survey"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.completed").value(false))
        .andExpect(jsonPath("$.skipped").value(false));
  }

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"survey:use"})
  void skipReturnsNoContentAndRecordsSkip() throws Exception {
    mvc.perform(post("/v1/me/style-survey/skip").with(csrf())).andExpect(status().isNoContent());
    verify(surveys).skip(7L);
  }

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"referral:use"})
  void skipWithoutSurveyAuthorityIsForbidden() throws Exception {
    mvc.perform(post("/v1/me/style-survey/skip").with(csrf())).andExpect(status().isForbidden());
    verifyNoInteractions(surveys);
  }

  @Test
  @WithMockUser(
      username = "7",
      authorities = {"referral:use"})
  void callerWithoutSurveyAuthorityIsForbidden() throws Exception {
    mvc.perform(post("/v1/me/style-survey").with(csrf()).contentType(JSON).content(VALID))
        .andExpect(status().isForbidden());
    verifyNoInteractions(surveys);
  }
}
