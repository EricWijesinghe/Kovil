package com.kovil.auth.internal;

import com.webauthn4j.WebAuthnManager;
import com.webauthn4j.authenticator.AuthenticatorImpl;
import com.webauthn4j.converter.AttestedCredentialDataConverter;
import com.webauthn4j.converter.util.ObjectConverter;
import com.webauthn4j.data.AuthenticationParameters;
import com.webauthn4j.data.AuthenticationRequest;
import com.webauthn4j.data.PublicKeyCredentialParameters;
import com.webauthn4j.data.PublicKeyCredentialType;
import com.webauthn4j.data.RegistrationData;
import com.webauthn4j.data.RegistrationParameters;
import com.webauthn4j.data.RegistrationRequest;
import com.webauthn4j.data.attestation.authenticator.AttestedCredentialData;
import com.webauthn4j.data.attestation.statement.COSEAlgorithmIdentifier;
import com.webauthn4j.data.client.Origin;
import com.webauthn4j.data.client.challenge.DefaultChallenge;
import com.webauthn4j.server.ServerProperty;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * WebAuthn ceremony checks (RP ID hash, origin, challenge, type, signature, UV/UP) delegated to
 * webauthn4j. Stateless: callers own challenge storage and credential persistence. shortcut:
 * webauthn4j 0.32 deprecates AuthenticatorImpl and the origin-set ServerProperty constructor; the
 * replacements (CredentialRecord, CoreServerProperty) need the flag data we do not store yet.
 * Migrate when the library is bumped.
 */
@SuppressWarnings("deprecation")
@Component
class PasskeyCeremony {

  static final int CHALLENGE_BYTES = 32;
  private static final SecureRandom RANDOM = new SecureRandom();
  private static final List<PublicKeyCredentialParameters> ALGORITHMS =
      List.of(
          new PublicKeyCredentialParameters(
              PublicKeyCredentialType.PUBLIC_KEY, COSEAlgorithmIdentifier.ES256),
          new PublicKeyCredentialParameters(
              PublicKeyCredentialType.PUBLIC_KEY, COSEAlgorithmIdentifier.RS256));

  /** Output of a verified registration: what the repository stores. */
  record Registered(byte[] credentialId, byte[] attestedCredentialData, long signCount) {}

  /** Raw assertion fields from the client, already base64url-decoded. */
  record Assertion(
      byte[] credentialId, byte[] authenticatorData, byte[] clientDataJson, byte[] signature) {}

  private final WebAuthnManager manager;
  private final AttestedCredentialDataConverter attestedConverter =
      new AttestedCredentialDataConverter(new ObjectConverter());
  private final PasskeyProperties props;

  PasskeyCeremony(WebAuthnManager manager, PasskeyProperties props) {
    this.manager = manager;
    this.props = props;
  }

  static byte[] newChallenge() {
    byte[] bytes = new byte[CHALLENGE_BYTES];
    RANDOM.nextBytes(bytes);
    return bytes;
  }

  static String encode(byte[] bytes) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  /** Throws IllegalArgumentException on malformed base64url. */
  static byte[] decode(String value) {
    return Base64.getUrlDecoder().decode(value);
  }

  /** Throws a webauthn4j exception when the attestation fails any check. */
  Registered register(byte[] challenge, byte[] attestationObject, byte[] clientDataJson) {
    RegistrationRequest request = new RegistrationRequest(attestationObject, clientDataJson);
    RegistrationParameters params =
        new RegistrationParameters(serverProperty(challenge), ALGORITHMS, true, true);
    RegistrationData data = manager.verify(request, params);
    var authData = data.getAttestationObject().getAuthenticatorData();
    AttestedCredentialData acd = authData.getAttestedCredentialData();
    return new Registered(
        acd.getCredentialId(), attestedConverter.convert(acd), authData.getSignCount());
  }

  /** Returns the authenticator's new signature counter. Throws on any failed check. */
  long authenticate(
      byte[] challenge, byte[] attestedCredentialData, long storedCount, Assertion a) {
    AuthenticatorImpl authenticator =
        new AuthenticatorImpl(attestedConverter.convert(attestedCredentialData), null, storedCount);
    AuthenticationRequest request =
        new AuthenticationRequest(
            a.credentialId(), null, a.authenticatorData(), a.clientDataJson(), a.signature());
    AuthenticationParameters params =
        new AuthenticationParameters(
            serverProperty(challenge), authenticator, List.of(a.credentialId()), true, true);
    return manager.verify(request, params).getAuthenticatorData().getSignCount();
  }

  private ServerProperty serverProperty(byte[] challenge) {
    Set<Origin> origins = props.origins().stream().map(Origin::create).collect(Collectors.toSet());
    return new ServerProperty(origins, props.rpId(), new DefaultChallenge(challenge));
  }
}
