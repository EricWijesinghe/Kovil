package com.kovil.auth.internal;

import com.kovil.auth.api.OtpChannel;
import com.kovil.shared.security.Role;
import com.kovil.user.api.UserDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Wire shapes for auth. Field names and limits follow packages/api/openapi.yaml. */
public final class AuthDtos {

  static final String E164 = "^\\+[1-9][0-9]{7,14}$";
  static final String OTP_CODE = "^[0-9]{6}$";

  private AuthDtos() {}

  public record Session(String accessToken, String refreshToken, UserDtos.Me me) {}

  public record PasswordSignUp(
      @NotBlank @Email @Size(max = 255) String email,
      @NotBlank @Size(min = 10, max = 128) String password,
      @NotBlank @Size(max = 100) String name,
      @NotNull LocalDate birthDate,
      @NotNull @Valid Consents consents,
      @Size(max = 2048) String turnstileToken) {}

  /**
   * Required consents (terms, privacy) must be true; marketing is optional. Stored with
   * termsVersion.
   */
  public record Consents(
      boolean terms,
      boolean privacy,
      boolean marketing,
      @NotBlank @Size(max = 32) String termsVersion) {}

  public record PasswordSignIn(
      @NotBlank @Email String email,
      @NotBlank @Size(max = 128) String password,
      @Size(max = 2048) String turnstileToken) {}

  public record EmailLinkToken(@NotBlank @Size(max = 128) String token) {}

  public record PasswordResetRequest(@NotBlank @Email @Size(max = 255) String email) {}

  public record PasswordReset(
      @NotBlank @Size(max = 128) String token,
      @NotBlank @Size(min = 10, max = 128) String password) {}

  public record EmailOtpRequest(
      @NotBlank @Email @Size(max = 255) String email, @Size(max = 2048) String turnstileToken) {}

  public record PhoneOtpRequest(
      @NotBlank @Pattern(regexp = E164) String phone, @Size(max = 2048) String turnstileToken) {}

  /**
   * {@code staffEnrollment} is the console's first-time MFA intent: when true the verify answers
   * only with an enrollment-only session (or a generic 401), never a customer session.
   */
  public record OtpVerify(
      @Email @Size(max = 255) String email,
      @Pattern(regexp = E164) String phone,
      @NotNull @Pattern(regexp = OTP_CODE) String code,
      Boolean staffEnrollment) {

    public OtpVerify(String email, String phone, String code) {
      this(email, phone, code, null);
    }

    public boolean wantsStaffEnrollment() {
      return Boolean.TRUE.equals(staffEnrollment);
    }
  }

  public record RefreshRequest(@NotBlank @Size(max = 512) String refreshToken) {}

  /** Authorization code from Kakao's redirect, plus the redirect URI the app used to get it. */
  public record KakaoSignIn(
      @NotBlank @Size(max = 2048) String code, @NotBlank @Size(max = 2048) String redirectUri) {}

  /** Native id_token from the Google or Apple SDK. */
  public record IdTokenSignIn(@NotBlank @Size(max = 4096) String idToken) {}

  /** A client id is null while its provider is dormant, so the app hides the button. */
  public record SignInOptions(
      String kakaoClientId,
      String googleIosClientId,
      String googleAndroidClientId,
      String googleWebClientId,
      String appleClientId) {}

  public record StaffChallengeRequest(
      @NotBlank @Email String email, @Size(max = 2048) String turnstileToken) {}

  /** TOTP code when enrolled; otherwise the OTP code sent to the caller's {@code channel}. */
  public record StepUpRequest(
      @NotNull @Pattern(regexp = OTP_CODE) String code, OtpChannel channel) {}

  public record StepUpOtpRequest(@NotNull OtpChannel channel) {}

  /** Opaque step-up token, valid for 5 min and bound to the caller. Send it in X-Step-Up-Token. */
  public record StepUpToken(String stepUpToken, Instant expiresAt) {}

  /** Accepts a 6-digit TOTP or a recovery code (XXXXX-XXXXX). */
  public record StaffTotpRequest(
      @NotBlank String challengeId, @NotNull @Size(max = 16) String code) {}

  /** passkey is null when auth.passkey is off; clients then fall back to TOTP. */
  public record LoginChallenge(String challengeId, Object passkey, boolean totpAllowed) {}

  /** Request options for navigator.credentials.get (WebAuthn assertion). */
  public record PasskeyRequestJson(
      String challenge,
      String rpId,
      String userVerification,
      List<CredentialRef> allowCredentials) {}

  public record CredentialRef(String id, String type) {}

  /** Registration options: the client builds the full PublicKeyCredentialCreationOptions. */
  public record PasskeyRegistrationOptions(
      String challengeId, String challenge, String rpId, String userId, String displayName) {}

  public record WebAuthnResponse(
      @Size(max = 8192) String clientDataJSON,
      @Size(max = 8192) String attestationObject,
      @Size(max = 8192) String authenticatorData,
      @Size(max = 8192) String signature) {}

  public record WebAuthnCredential(
      @NotBlank @Size(max = 512) String id, @NotNull @Valid WebAuthnResponse response) {}

  /** Registration (attestation) and sign-in (assertion) share this body. */
  public record PasskeyVerifyRequest(
      @NotBlank @Size(max = 64) String challengeId,
      @NotNull @Valid WebAuthnCredential credential) {}

  public record AdminMe(UUID id, String displayName, List<Role> roles, boolean mfaEnrolled) {}

  /** Base32 secret for manual entry and the otpauth URI the console renders as a QR code. */
  public record TotpSetup(String secret, String otpauthUri) {}

  public record TotpConfirm(@NotBlank @Pattern(regexp = "[0-9]{6}") String code) {}

  /** Shown once, right after enrollment. */
  public record RecoveryCodes(List<String> codes) {}
}
