package com.kovil.referral.internal;

import static com.kovil.referral.internal.ReferralRules.DAY;
import static com.kovil.referral.internal.ReferralRules.MAX_ATTRIBUTIONS_PER_IP_PER_DAY;
import static com.kovil.referral.internal.ReferralRules.MAX_DEVICE_ID_LENGTH;
import static com.kovil.referral.internal.ReferralRules.MAX_REFERRALS_PER_REFERRER_PER_DAY;
import static com.kovil.referral.internal.ReferralRules.MAX_WELCOME_PACKS_PER_IP_PER_DAY;
import static com.kovil.referral.internal.ReferralRules.NEW_ACCOUNT_WINDOW;

import com.kovil.referral.api.ReferralDtos.ClaimResult;
import com.kovil.referral.api.ReferralEvents;
import com.kovil.shared.crypto.BlindIndex;
import java.time.Instant;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Signup claim: fingerprint the account, issue the welcome pack, attribute an optional code. Only
 * accounts younger than {@link ReferralRules#NEW_ACCOUNT_WINDOW} may claim.
 */
@Service
public class ReferralClaimService {

  private final ReferralRepository repository;
  private final BlindIndex blindIndex;
  private final ApplicationEventPublisher events;

  public ReferralClaimService(
      ReferralRepository repository, BlindIndex blindIndex, ApplicationEventPublisher events) {
    this.repository = repository;
    this.blindIndex = blindIndex;
    this.events = events;
  }

  public ClaimResult claim(long userId, String rawCode, String ip, String rawDevice) {
    Instant now = Instant.now();
    Instant created = repository.accountCreatedAt(userId).orElseThrow(ReferralErrors::userNotFound);
    if (created.isBefore(now.minus(NEW_ACCOUNT_WINDOW))) {
      return new ClaimResult(false, false);
    }
    String deviceHash = hash("referral-device", truncate(rawDevice));
    String ipHash = hash("referral-ip", ip);
    repository.insertFingerprint(userId, deviceHash, ipHash);
    boolean welcome = issueWelcomePack(userId, deviceHash, ipHash, now);
    boolean applied = attribute(userId, rawCode, deviceHash, ipHash, now);
    return new ClaimResult(welcome, applied);
  }

  private boolean issueWelcomePack(long userId, String deviceHash, String ipHash, Instant now) {
    if (repository.welcomeBlocked(
        deviceHash, ipHash, now.minus(DAY), MAX_WELCOME_PACKS_PER_IP_PER_DAY)) {
      return false;
    }
    boolean issued = repository.insertWelcomePack(userId, ReferralEvents.WELCOME_BUNDLE);
    if (issued) {
      events.publishEvent(
          new ReferralEvents.WelcomePackRequested(userId, ReferralEvents.WELCOME_BUNDLE));
    }
    return issued;
  }

  private boolean attribute(
      long userId, String rawCode, String deviceHash, String ipHash, Instant now) {
    if (rawCode == null || rawCode.isBlank()) {
      return false;
    }
    String code = ReferralCodes.parse(rawCode).orElseThrow(ReferralErrors::codeNotFound);
    long referrerId = repository.findReferrerId(code).orElseThrow(ReferralErrors::codeNotFound);
    if (referrerId == userId) {
      throw ReferralErrors.selfReferral();
    }
    Optional<String> blockReason = fraudReason(referrerId, userId, deviceHash, ipHash, now);
    String status = blockReason.isPresent() ? "BLOCKED" : "ATTRIBUTED";
    boolean inserted =
        repository.insertReferral(referrerId, userId, code, status, blockReason.orElse(null)) == 1;
    return inserted && blockReason.isEmpty();
  }

  private Optional<String> fraudReason(
      long referrerId, long refereeId, String deviceHash, String ipHash, Instant now) {
    if (repository.sharesDeviceOrIpWithReferrer(referrerId, deviceHash, ipHash)) {
      return Optional.of("DEVICE_OR_IP_MATCH");
    }
    if (repository.samePhone(referrerId, refereeId)) {
      return Optional.of("PHONE_MATCH");
    }
    if (repository.attributionsByReferrerSince(referrerId, now.minus(DAY))
        >= MAX_REFERRALS_PER_REFERRER_PER_DAY) {
      return Optional.of("REFERRER_VELOCITY");
    }
    if (repository.attributionsFromIpSince(ipHash, now.minus(DAY))
        >= MAX_ATTRIBUTIONS_PER_IP_PER_DAY) {
      return Optional.of("IP_VELOCITY");
    }
    return Optional.empty();
  }

  private String hash(String domain, String value) {
    return value == null ? null : blindIndex.of(domain, value);
  }

  private static String truncate(String value) {
    if (value == null || value.length() <= MAX_DEVICE_ID_LENGTH) {
      return value;
    }
    return value.substring(0, MAX_DEVICE_ID_LENGTH);
  }
}
