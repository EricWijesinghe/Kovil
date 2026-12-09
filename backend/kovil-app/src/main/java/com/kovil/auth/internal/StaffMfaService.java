package com.kovil.auth.internal;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff TOTP enrollment: the secret is pending until a code verifies, then the factor goes live
 * together with ten single-use recovery codes (shown once).
 */
@Service
public class StaffMfaService {

  /** RFC 4226 recommends a 160-bit shared secret for HMAC-SHA1. */
  private static final int SECRET_BYTES = 20;

  private static final String ISSUER = "KOVIL";
  private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
  private static final int BASE32_BITS = 5;
  private static final int BYTE_BITS = 8;
  private static final int BASE32_MASK = 0x1f;

  private final UserAccounts accounts;
  private final IdentityRepository identities;
  private final FieldCipher cipher;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  StaffMfaService(
      UserAccounts accounts, IdentityRepository identities, FieldCipher cipher, Clock clock) {
    this.accounts = accounts;
    this.identities = identities;
    this.cipher = cipher;
    this.clock = clock;
  }

  /** Starts or restarts enrollment. Calling again replaces the pending secret. */
  @Transactional
  public AuthDtos.TotpSetup start(UUID publicId) {
    UserAccount user = accounts.require(publicId);
    if (identities.hasTotp(user.id())) {
      throw alreadyEnrolled();
    }
    byte[] key = new byte[SECRET_BYTES];
    random.nextBytes(key);
    identities.upsertPendingTotp(user.id(), cipher.encrypt(encodeKey(key)));
    String secret = base32(key);
    return new AuthDtos.TotpSetup(secret, otpauthUri(user.displayName(), secret));
  }

  /**
   * Activates TOTP when the code matches the pending secret, and returns the recovery codes once.
   */
  @Transactional
  public AuthDtos.RecoveryCodes confirm(UUID publicId, String code) {
    UserAccount user = accounts.require(publicId);
    if (identities.hasTotp(user.id())) {
      throw alreadyEnrolled();
    }
    byte[] pendingEnc =
        identities
            .findPendingTotp(user.id())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.BAD_REQUEST,
                        ErrorCode.VALIDATION_FAILED,
                        "No TOTP enrollment in progress"));
    byte[] key = Base64.getDecoder().decode(cipher.decrypt(pendingEnc));
    long step = TotpVerifier.matchingStep(key, code, clock.instant());
    if (step < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Invalid code");
    }
    List<String> codes = StaffRecoveryCodes.generate(random);
    identities.insertTotp(user.id(), pendingEnc, step);
    identities.replaceRecoveryCodes(
        user.id(), codes.stream().map(StaffRecoveryCodes::hash).toList());
    return new AuthDtos.RecoveryCodes(codes);
  }

  private static String encodeKey(byte[] key) {
    return Base64.getEncoder().encodeToString(key);
  }

  private static String otpauthUri(String account, String secret) {
    String label =
        URLEncoder.encode(ISSUER + ":" + account, StandardCharsets.UTF_8).replace("+", "%20");
    return "otpauth://totp/"
        + label
        + "?secret="
        + secret
        + "&issuer="
        + ISSUER
        + "&algorithm=SHA1&digits=6&period=30";
  }

  /** RFC 4648 base32 without padding, as authenticator apps expect. */
  static String base32(byte[] data) {
    StringBuilder out = new StringBuilder();
    int buffer = 0;
    int bits = 0;
    for (byte b : data) {
      buffer = (buffer << BYTE_BITS) | (b & 0xff);
      bits += BYTE_BITS;
      while (bits >= BASE32_BITS) {
        out.append(BASE32.charAt((buffer >> (bits - BASE32_BITS)) & BASE32_MASK));
        bits -= BASE32_BITS;
      }
    }
    if (bits > 0) {
      out.append(BASE32.charAt((buffer << (BASE32_BITS - bits)) & BASE32_MASK));
    }
    return out.toString();
  }

  private static ApiException alreadyEnrolled() {
    return new ApiException(
        HttpStatus.CONFLICT, ErrorCode.VALIDATION_FAILED, "TOTP already enrolled");
  }
}
