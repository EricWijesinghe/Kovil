package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.ClientInfo;
import com.kovil.auth.internal.KakaoLoginService;
import com.kovil.auth.internal.OtpLoginService;
import com.kovil.auth.internal.PasswordAuthService;
import com.kovil.auth.internal.PasswordEmailService;
import com.kovil.auth.internal.SessionService;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer sign-in. Unauthenticated routes are listed in SecurityConfig.PUBLIC_ROUTES; logout
 * requires a valid token.
 */
@RestController
@RequestMapping("/v1/auth")
public class CustomerAuthController {

  private final PasswordAuthService passwords;
  private final OtpLoginService otp;
  private final SessionService sessions;
  private final KakaoLoginService kakao;
  private final PasswordEmailService emails;

  public CustomerAuthController(
      PasswordAuthService passwords,
      OtpLoginService otp,
      SessionService sessions,
      KakaoLoginService kakao,
      PasswordEmailService emails) {
    this.passwords = passwords;
    this.otp = otp;
    this.sessions = sessions;
    this.kakao = kakao;
    this.emails = emails;
  }

  @GetMapping("/sign-in-options")
  @PreAuthorize("permitAll()")
  public AuthDtos.SignInOptions signInOptions() {
    return new AuthDtos.SignInOptions(kakao.clientId().orElse(null));
  }

  @PostMapping("/kakao/sign-in")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session kakaoSignIn(
      @Valid @RequestBody AuthDtos.KakaoSignIn body, HttpServletRequest request) {
    return kakao.signIn(body.code(), body.redirectUri(), ClientInfo.from(request));
  }

  @PostMapping("/password/sign-up")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> signUp(
      @Valid @RequestBody AuthDtos.PasswordSignUp body, HttpServletRequest request) {
    passwords.signUp(body, ClientInfo.from(request));
    return ResponseEntity.accepted().build();
  }

  /** Verification mail link (C-09). The account gets its session on the next sign-in. */
  @PostMapping("/email/verify")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> verifyEmail(@Valid @RequestBody AuthDtos.LinkToken body) {
    emails.verifyEmail(body.token());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/email/resend")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> resendVerification(
      @Valid @RequestBody AuthDtos.EmailLinkRequest body, HttpServletRequest request) {
    emails.resendVerification(body.email(), body.turnstileToken(), ClientInfo.from(request));
    return ResponseEntity.accepted().build();
  }

  /** Same answer for every address, so the response never reveals an account (C-11). */
  @PostMapping("/password/reset")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> requestPasswordReset(
      @Valid @RequestBody AuthDtos.EmailLinkRequest body, HttpServletRequest request) {
    emails.requestReset(body.email(), body.turnstileToken(), ClientInfo.from(request));
    return ResponseEntity.accepted().build();
  }

  @PostMapping("/password/reset/confirm")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> confirmPasswordReset(
      @Valid @RequestBody AuthDtos.PasswordResetConfirm body) {
    emails.confirmReset(body.token(), body.password());
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/password/sign-in")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session signIn(
      @Valid @RequestBody AuthDtos.PasswordSignIn body, HttpServletRequest request) {
    return passwords.signIn(body, ClientInfo.from(request));
  }

  @PostMapping("/otp/email")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> requestEmailOtp(
      @Valid @RequestBody AuthDtos.EmailOtpRequest body, HttpServletRequest request) {
    String deviceId =
        otp.requestEmail(body.email(), body.turnstileToken(), ClientInfo.from(request));
    return ResponseEntity.accepted().header(ClientInfo.DEVICE_HEADER, deviceId).build();
  }

  @PostMapping("/otp/phone")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> requestPhoneOtp(
      @Valid @RequestBody AuthDtos.PhoneOtpRequest body, HttpServletRequest request) {
    String deviceId =
        otp.requestPhone(body.phone(), body.turnstileToken(), ClientInfo.from(request));
    return ResponseEntity.accepted().header(ClientInfo.DEVICE_HEADER, deviceId).build();
  }

  @PostMapping("/otp/verify")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session verifyOtp(
      @Valid @RequestBody AuthDtos.OtpVerify body, HttpServletRequest request) {
    return otp.verify(body, ClientInfo.from(request), request.getHeader(BOOTSTRAP_TOKEN_HEADER));
  }

  /**
   * Sent once, by the owner, to arm the DEVELOPER bootstrap. Ignored unless the server has it set.
   */
  static final String BOOTSTRAP_TOKEN_HEADER = "X-Developer-Bootstrap-Token";

  /** Body is optional so a future web cookie flow can omit it; mobile always sends the token. */
  @PostMapping("/refresh")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session refresh(
      @Valid @RequestBody(required = false) AuthDtos.RefreshRequest body,
      HttpServletRequest request) {
    if (body == null) {
      throw new ApiException(
          HttpStatus.UNAUTHORIZED, ErrorCode.REFRESH_INVALID, "Invalid refresh token");
    }
    return sessions.refresh(body.refreshToken(), ClientInfo.from(request));
  }

  @PostMapping("/logout")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt jwt) {
    sessions.logout(UUID.fromString(jwt.getClaimAsString("sid")));
    return ResponseEntity.noContent().build();
  }
}
