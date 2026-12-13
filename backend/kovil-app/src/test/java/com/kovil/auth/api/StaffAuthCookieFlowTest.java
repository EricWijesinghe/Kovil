package com.kovil.auth.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.AuthProperties;
import com.kovil.auth.internal.ClientInfo;
import com.kovil.auth.internal.SessionService;
import com.kovil.auth.internal.StaffLoginService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * Staff sign-in as a browser runs it: the access token comes back in JSON, the refresh token only
 * as an HttpOnly cookie, and refresh rotates the cookie.
 */
class StaffAuthCookieFlowTest {

  private final StaffLoginService staff = mock(StaffLoginService.class);
  private final SessionService sessions = mock(SessionService.class);
  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    var props = new AuthProperties("{}", null, null, null, null, Duration.ofHours(8), null, 0);
    mvc =
        MockMvcBuilders.standaloneSetup(
                new StaffAuthController(staff, sessions, new StaffSessionCookies(props)))
            .setControllerAdvice(new com.kovil.shared.web.ApiExceptionHandler())
            .build();
  }

  @Test
  void totpLoginKeepsRefreshTokenOutOfTheBody() throws Exception {
    when(staff.completeTotp(eq("challenge-1"), eq("123456"), any(ClientInfo.class)))
        .thenReturn(new AuthDtos.Session("access-1", "refresh-1", null));

    mvc.perform(
            post("/v1/admin/auth/totp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"challengeId\":\"challenge-1\",\"code\":\"123456\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value("access-1"))
        .andExpect(jsonPath("$.refreshToken").doesNotExist())
        .andExpect(
            header()
                .string(
                    "Set-Cookie", org.hamcrest.Matchers.containsString("kovil_staff_rt=refresh-1")))
        .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("HttpOnly")))
        .andExpect(
            header().string("Set-Cookie", org.hamcrest.Matchers.containsString("SameSite=Strict")));
  }

  @Test
  void refreshReadsTheCookieAndRotatesIt() throws Exception {
    when(sessions.refreshStaff(eq("refresh-1"), any(ClientInfo.class)))
        .thenReturn(new AuthDtos.Session("access-2", "refresh-2", null));

    mvc.perform(
            post("/v1/admin/auth/refresh")
                .cookie(new Cookie(StaffSessionCookies.NAME, "refresh-1")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value("access-2"))
        .andExpect(jsonPath("$.refreshToken").doesNotExist())
        .andExpect(
            header()
                .string(
                    "Set-Cookie",
                    org.hamcrest.Matchers.containsString("kovil_staff_rt=refresh-2")));
    verify(sessions).refreshStaff(eq("refresh-1"), any(ClientInfo.class));
  }

  @Test
  void nativeAppGetsTheRefreshTokenInTheBodyAndNoCookie() throws Exception {
    when(staff.completeTotp(eq("challenge-1"), eq("123456"), any(ClientInfo.class)))
        .thenReturn(new AuthDtos.Session("access-1", "refresh-1", null));

    mvc.perform(
            post("/v1/admin/auth/totp")
                .header(StaffSessionCookies.CLIENT_HEADER, StaffSessionCookies.NATIVE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"challengeId\":\"challenge-1\",\"code\":\"123456\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value("access-1"))
        .andExpect(jsonPath("$.refreshToken").value("refresh-1"))
        .andExpect(header().doesNotExist("Set-Cookie"));
  }

  @Test
  void aBrowserSendingTheNativeHeaderStillOnlyGetsTheCookie() throws Exception {
    when(staff.completeTotp(eq("challenge-1"), eq("123456"), any(ClientInfo.class)))
        .thenReturn(new AuthDtos.Session("access-1", "refresh-1", null));

    for (String[] browserHeader :
        new String[][] {{"Origin", "https://console.kovilstyle.com"}, {"Sec-Fetch-Mode", "cors"}}) {
      mvc.perform(
              post("/v1/admin/auth/totp")
                  .header(StaffSessionCookies.CLIENT_HEADER, StaffSessionCookies.NATIVE)
                  .header(browserHeader[0], browserHeader[1])
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("{\"challengeId\":\"challenge-1\",\"code\":\"123456\"}"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.refreshToken").doesNotExist())
          .andExpect(
              header()
                  .string(
                      "Set-Cookie",
                      org.hamcrest.Matchers.containsString("kovil_staff_rt=refresh-1")));
    }
  }

  @Test
  void nativeRefreshReadsTheBodyAndRotatesInTheBody() throws Exception {
    when(sessions.refreshStaff(eq("refresh-1"), any(ClientInfo.class)))
        .thenReturn(new AuthDtos.Session("access-2", "refresh-2", null));

    mvc.perform(
            post("/v1/admin/auth/refresh")
                .header(StaffSessionCookies.CLIENT_HEADER, StaffSessionCookies.NATIVE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"refresh-1\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.refreshToken").value("refresh-2"))
        .andExpect(header().doesNotExist("Set-Cookie"));
  }

  @Test
  void nativeRefreshNeverTurnsTheBrowserCookieIntoABodyToken() throws Exception {
    mvc.perform(
            post("/v1/admin/auth/refresh")
                .header(StaffSessionCookies.CLIENT_HEADER, StaffSessionCookies.NATIVE)
                .cookie(new Cookie(StaffSessionCookies.NAME, "refresh-1")))
        .andExpect(status().isUnauthorized());
    verify(sessions, never()).refreshStaff(any(), any());
  }

  @Test
  void browserRefreshIgnoresABodyToken() throws Exception {
    mvc.perform(
            post("/v1/admin/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"refresh-1\"}"))
        .andExpect(status().isUnauthorized());
    verify(sessions, never()).refreshStaff(any(), any());
  }

  @Test
  void logoutExpiresTheCookie() throws Exception {
    var controller =
        new StaffAuthController(
            staff,
            sessions,
            new StaffSessionCookies(
                new AuthProperties("{}", null, null, null, null, null, null, 0)));
    var response = new org.springframework.mock.web.MockHttpServletResponse();
    controller.logout(
        org.springframework.security.oauth2.jwt.Jwt.withTokenValue("t")
            .header("alg", "none")
            .claim("sid", "00000000-0000-0000-0000-000000000001")
            .build(),
        response);

    assertThat(response.getHeader("Set-Cookie")).contains("kovil_staff_rt=;").contains("Max-Age=0");
  }
}
