package com.kovil.auth.internal;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import com.kovil.user.api.UserStatus;
import com.webauthn4j.converter.exception.DataConversionException;
import com.webauthn4j.verifier.exception.VerificationException;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Passkey registration and sign-in for customers. Staff sign-in reuses authenticate() through
 * StaffLoginService. Every failure is one generic INVALID_CREDENTIALS so responses do not reveal
 * which step failed.
 */
@Service
public class PasskeyService {

  private final PasskeyProperties props;
  private final PasskeyCeremony ceremony;
  private final PasskeyChallenges challenges;
  private final PasskeyRepository repo;
  private final UserAccounts accounts;
  private final SessionService sessions;
  private final RateLimiter limiter;

  PasskeyService(
      PasskeyProperties props,
      PasskeyCeremony ceremony,
      PasskeyChallenges challenges,
      PasskeyRepository repo,
      UserAccounts accounts,
      SessionService sessions,
      RateLimiter limiter) {
    this.props = props;
    this.ceremony = ceremony;
    this.challenges = challenges;
    this.repo = repo;
    this.accounts = accounts;
    this.sessions = sessions;
    this.limiter = limiter;
  }

  public boolean enabled() {
    return props.enabled();
  }

  public AuthDtos.PasskeyRegistrationOptions registrationOptions(UUID publicId) {
    requireEnabled();
    UserAccount user = accounts.require(publicId);
    PasskeyChallenges.Pending pending = challenges.issue(user.id());
    return new AuthDtos.PasskeyRegistrationOptions(
        pending.id(),
        PasskeyCeremony.encode(pending.challenge()),
        props.rpId(),
        PasskeyCeremony.encode(uuidBytes(user.publicId())),
        user.displayName());
  }

  public void register(UUID publicId, AuthDtos.PasskeyVerifyRequest body) {
    requireEnabled();
    UserAccount user = accounts.require(publicId);
    PasskeyChallenges.Pending pending =
        challenges
            .take(body.challengeId())
            .filter(p -> Objects.equals(p.userId(), user.id()))
            .orElseThrow(PasskeyService::invalid);
    AuthDtos.WebAuthnResponse response = body.credential().response();
    PasskeyCeremony.Registered registered;
    try {
      registered =
          ceremony.register(
              pending.challenge(),
              bytes(response.attestationObject()),
              bytes(response.clientDataJSON()));
    } catch (VerificationException | DataConversionException e) {
      throw invalid();
    }
    store(user.id(), registered);
  }

  /** Sign-in options for a discoverable credential: no account is named up front. */
  public AuthDtos.LoginChallenge assertionOptions() {
    requireEnabled();
    PasskeyChallenges.Pending pending = challenges.issue(null);
    return new AuthDtos.LoginChallenge(pending.id(), requestOptions(pending.challenge()), false);
  }

  public AuthDtos.PasskeyRequestJson requestOptions(byte[] challenge) {
    return new AuthDtos.PasskeyRequestJson(
        PasskeyCeremony.encode(challenge), props.rpId(), "required", List.of());
  }

  public AuthDtos.Session loginCustomer(AuthDtos.PasskeyVerifyRequest body, ClientInfo info) {
    requireEnabled();
    limiter.consume(info.ip(), AuthRateLimits.SIGN_IN);
    PasskeyChallenges.Pending pending =
        challenges.take(body.challengeId()).orElseThrow(PasskeyService::invalid);
    long userId = authenticate(pending.challenge(), body.credential());
    UserAccount user =
        accounts
            .findById(userId)
            .filter(u -> u.status() == UserStatus.ACTIVE && !StaffLoginService.isStaff(u))
            .orElseThrow(PasskeyService::invalid);
    return sessions.start(user, LoginEvents.Method.PASSKEY, info);
  }

  /** Verifies an assertion against a server challenge and returns the owning account id. */
  public long authenticate(byte[] challenge, AuthDtos.WebAuthnCredential credential) {
    requireEnabled();
    byte[] credentialId = bytes(credential.id());
    PasskeyRepository.Stored stored =
        repo.findByCredentialId(credentialId).orElseThrow(PasskeyService::invalid);
    AuthDtos.WebAuthnResponse response = credential.response();
    PasskeyCeremony.Assertion assertion =
        new PasskeyCeremony.Assertion(
            credentialId,
            bytes(response.authenticatorData()),
            bytes(response.clientDataJSON()),
            bytes(response.signature()));
    long newCount;
    try {
      newCount =
          ceremony.authenticate(
              challenge, stored.attestedCredential(), stored.signCount(), assertion);
    } catch (VerificationException | DataConversionException e) {
      throw invalid();
    }
    if (!repo.advanceCounter(stored.id(), newCount)) {
      throw invalid();
    }
    return stored.userId();
  }

  private void store(long userId, PasskeyCeremony.Registered registered) {
    try {
      repo.insert(
          userId,
          registered.credentialId(),
          registered.attestedCredentialData(),
          registered.signCount());
    } catch (DuplicateKeyException e) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.PASSKEY_INVALID, "Passkey is already registered");
    }
  }

  private void requireEnabled() {
    if (!props.enabled()) {
      throw new ApiException(
          HttpStatus.NOT_FOUND, ErrorCode.FEATURE_DISABLED, "Passkey login is not enabled");
    }
  }

  /** Malformed or missing base64url is a failed credential, not a server error. */
  private static byte[] bytes(String value) {
    if (value == null) {
      throw invalid();
    }
    try {
      return PasskeyCeremony.decode(value);
    } catch (IllegalArgumentException e) {
      throw invalid();
    }
  }

  private static byte[] uuidBytes(UUID id) {
    return ByteBuffer.allocate(16)
        .putLong(id.getMostSignificantBits())
        .putLong(id.getLeastSignificantBits())
        .array();
  }

  private static ApiException invalid() {
    return new ApiException(
        HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS, "Invalid credentials");
  }
}
