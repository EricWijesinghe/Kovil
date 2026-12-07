package com.kovil.auth.internal;

import com.kovil.auth.api.OtpChannel;
import com.kovil.auth.api.OtpSender;
import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * One-time codes: 6 digits, 5 min TTL, 5 attempts, HMAC-SHA256 at rest. The sixth attempt on a live
 * code returns OTP_LOCKED. Only the newest code per destination is live.
 */
@Service
class OtpService {

  private static final String HASH_DOMAIN = "otp";
  private static final String PURPOSE = "SIGN_IN";
  private static final int CODE_SPACE = 1_000_000;
  private static final int CODE_DIGITS = 6;

  private final OtpStore store;
  private final DeviceIds devices;
  private final OtpSender sender;
  private final BlindIndex blindIndex;
  private final RateLimiter limiter;
  private final OtpSendBackoff backoff;
  private final AuthProperties properties;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  OtpService(
      OtpStore store,
      DeviceIds devices,
      OtpSender sender,
      BlindIndex blindIndex,
      RateLimiter limiter,
      OtpSendBackoff backoff,
      AuthProperties properties,
      Clock clock) {
    this.store = store;
    this.devices = devices;
    this.sender = sender;
    this.blindIndex = blindIndex;
    this.limiter = limiter;
    this.backoff = backoff;
    this.properties = properties;
    this.clock = clock;
  }

  /**
   * Destination must already be normalised (email lower-cased, phone E.164). Throttles are keyed on
   * IP, verified device and destination only, so the response never depends on whether an account
   * exists. Returns the device id the client should keep: its own when verified, else a fresh one.
   */
  String send(OtpChannel channel, String destination, ClientInfo info) {
    String bidx = targetIndex(channel, destination);
    Instant now = clock.instant();
    limiter.consume(info.ip(), AuthRateLimits.OTP_SEND_IP);
    Optional<String> device = devices.verify(info.deviceId());
    if (device.isPresent()) {
      limiter.consume(device.get(), AuthRateLimits.OTP_SEND_DEVICE);
    } else {
      // Unverified ids share one stricter IP bucket, so rotating ids buys nothing.
      limiter.consume("unverified:" + info.ip(), AuthRateLimits.OTP_SEND_UNVERIFIED_DEVICE);
    }
    limiter.consume(bidx, AuthRateLimits.OTP_SEND);
    backoff.checkAndRecord(bidx, now);
    String code = newCode();
    store.invalidateActive(bidx);
    store.insert(
        channel, bidx, hashCode(bidx, code), info.ip(), now, now.plus(properties.otpTtl()));
    sender.send(channel, destination, code);
    return device.isPresent() ? info.deviceId() : devices.issue();
  }

  void verify(OtpChannel channel, String destination, String code) {
    String bidx = targetIndex(channel, destination);
    Instant now = clock.instant();
    Optional<OtpStore.Attempt> attempt = store.claimAttempt(bidx, now, properties.otpMaxAttempts());
    if (attempt.isEmpty()) {
      throw store.hasActive(bidx, now) ? locked() : invalid();
    }
    // The attempt is counted before the comparison, so a correct guess still uses up the budget.
    boolean matches =
        MessageDigest.isEqual(
            attempt.get().codeHash().getBytes(StandardCharsets.UTF_8),
            hashCode(bidx, code).getBytes(StandardCharsets.UTF_8));
    if (!matches || !store.consume(attempt.get().id())) {
      throw invalid();
    }
  }

  private String targetIndex(OtpChannel channel, String destination) {
    return blindIndex.of(channel.name().toLowerCase(Locale.ROOT), destination);
  }

  private String hashCode(String bidx, String code) {
    return blindIndex.of(HASH_DOMAIN, PURPOSE + '|' + bidx + '|' + code);
  }

  private String newCode() {
    return String.format(Locale.ROOT, "%0" + CODE_DIGITS + "d", random.nextInt(CODE_SPACE));
  }

  static ApiException invalid() {
    return new ApiException(
        HttpStatus.UNAUTHORIZED, ErrorCode.OTP_INVALID, "Invalid or expired code");
  }

  static ApiException locked() {
    return new ApiException(
        HttpStatus.TOO_MANY_REQUESTS,
        ErrorCode.OTP_LOCKED,
        "Too many attempts; request a new code");
  }
}
