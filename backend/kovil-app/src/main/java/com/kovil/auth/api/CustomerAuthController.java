package com.kovil.auth.api;

import com.kovil.auth.internal.AppleLoginService;
import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.ClientInfo;
import com.kovil.auth.internal.EmailLinkService;
import com.kovil.auth.internal.GoogleLoginService;
import com.kovil.auth.internal.KakaoLoginService;
import com.kovil.auth.internal.OtpLoginService;
import com.kovil.auth.internal.PasswordAuthService;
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
  private final GoogleLoginService google;
  private final AppleLoginService apple;
  private final EmailLinkService links;

  public CustomerAuthController(
      PasswordAuthService passwords,
      OtpLoginService otp,
      SessionService sessions,
      KakaoLoginService kakao,
      GoogleLoginService google,
      AppleLoginService apple,
      EmailLinkService links) {
    this.passwords = passwords;
    this.otp = otp;
    this.sessions = sessions;
    this.kakao = kakao;
    this.google = google;
    this.apple = apple;
    this.links = links;
  }

  @GetMapping("/sign-in-options")
  @PreAuthorize("permitAll()")
  public AuthDtos.SignInOptions signInOptions() {
    return new AuthDtos.SignInOptions(
        kakao.clientId().orElse(null),
        google.iosClientId().orElse(null),
        google.androidClientId().orElse(null),
        google.webClientId().orElse(null),
        apple.clientId().orElse(null));
  }

  @PostMapping("/kakao/sign-in")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session kakaoSignIn(
      @Valid @RequestBody AuthDtos.KakaoSignIn body, HttpServletRequest request) {
    return kakao.signIn(body.code(), body.redirectUri(), ClientInfo.from(request));
  }

  @PostMapping("/google/sign-in")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session googleSignIn(
      @Valid @RequestBody AuthDtos.IdTokenSignIn body, HttpServletRequest request) {
    return google.signIn(body.idToken(), ClientInfo.from(request));
  }

  @PostMapping("/apple/sign-in")
  @PreAuthorize("permitAll()")
  public AuthDtos.Session appleSignIn(
      @Valid @RequestBody AuthDtos.IdTokenSignIn body, HttpServletRequest request) {
    return apple.signIn(body.idToken(), ClientInfo.from(request));
  }

  @PostMapping("/password/sign-up")
  @PreAuthorize("permitAll()")
  public ResponseEntity<AuthDtos.Session> signUp(
      @Valid @RequestBody AuthDtos.PasswordSignUp body, HttpServletRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(passwords.signUp(body, ClientInfo.from(request)));
  }

  @PostMapping("/password/verify-email/resend")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<Void> resendVerification(@AuthenticationPrincipal Jwt jwt) {
    links.resendVerification(UUID.fromString(jwt.getSubject()));
    return ResponseEntity.accepted().build();
  }

  @PostMapping("/password/verify-email/confirm")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> confirmVerification(
      @Valid @RequestBody AuthDtos.EmailLinkToken body) {
    links.verifyEmail(body.token());
    return ResponseEntity.noContent().build();
  }

  /** Always 202, whether or not the email has an account. */
  @PostMapping("/password/reset")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> requestPasswordReset(
      @Valid @RequestBody AuthDtos.PasswordResetRequest body, HttpServletRequest request) {
    links.requestPasswordReset(body.email(), ClientInfo.from(request));
    return ResponseEntity.accepted().build();
  }

  @PostMapping("/password/reset/confirm")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> confirmPasswordReset(
      @Valid @RequestBody AuthDtos.PasswordReset body) {
    links.resetPassword(body.token(), body.password());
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
