package com.kovil.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class StaffSessionCookiesTest {

  @Test
  void refreshCookieIsHttpOnlySecureStrictAndScopedToStaffAuth() {
    String header = StaffSessionCookies.cookie("opaque", Duration.ofHours(8)).toString();

    assertThat(header)
        .startsWith("kovil_staff_rt=opaque")
        .contains("HttpOnly")
        .contains("Secure")
        .contains("SameSite=Strict")
        .contains("Path=/v1/admin/auth")
        .contains("Max-Age=28800");
  }

  @Test
  void clearingExpiresTheCookieImmediately() {
    String header = StaffSessionCookies.cookie("", Duration.ZERO).toString();

    assertThat(header).startsWith("kovil_staff_rt=;").contains("Max-Age=0");
  }
}
