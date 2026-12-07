package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.webauthn4j.WebAuthnManager;
import com.webauthn4j.verifier.exception.VerificationException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Software-authenticator ceremonies run through the real webauthn4j verifier. */
class PasskeyCeremonyTest {

  private static final String ORIGIN = SoftAuthenticator.ORIGIN;
  private PasskeyCeremony ceremony;
  private SoftAuthenticator authenticator;

  @BeforeEach
  void setUp() throws Exception {
    PasskeyProperties props = new PasskeyProperties(true, SoftAuthenticator.RP_ID, List.of(ORIGIN));
    ceremony = new PasskeyCeremony(WebAuthnManager.createNonStrictWebAuthnManager(), props);
    authenticator = new SoftAuthenticator();
  }

  @Test
  void registrationThenAssertionVerifiesAndAdvancesCounter() throws Exception {
    byte[] regChallenge = PasskeyCeremony.newChallenge();
    PasskeyCeremony.Registered reg =
        ceremony.register(
            regChallenge,
            authenticator.attestationObject(0),
            authenticator.clientData("webauthn.create", regChallenge, ORIGIN));
    assertThat(reg.credentialId()).isEqualTo(authenticator.credentialId());

    byte[] loginChallenge = PasskeyCeremony.newChallenge();
    byte[] clientData = authenticator.clientData("webauthn.get", loginChallenge, ORIGIN);
    SoftAuthenticator.Assertion sig = authenticator.assertion(clientData, 1);
    long newCount =
        ceremony.authenticate(
            loginChallenge,
            reg.attestedCredentialData(),
            reg.signCount(),
            new PasskeyCeremony.Assertion(
                authenticator.credentialId(),
                sig.authenticatorData(),
                clientData,
                sig.signature()));

    assertThat(newCount).isEqualTo(1L);
  }

  @Test
  void assertionWithWrongChallengeIsRejected() throws Exception {
    byte[] regChallenge = PasskeyCeremony.newChallenge();
    PasskeyCeremony.Registered reg =
        ceremony.register(
            regChallenge,
            authenticator.attestationObject(0),
            authenticator.clientData("webauthn.create", regChallenge, ORIGIN));
    byte[] signedChallenge = PasskeyCeremony.newChallenge();
    byte[] clientData = authenticator.clientData("webauthn.get", signedChallenge, ORIGIN);
    SoftAuthenticator.Assertion sig = authenticator.assertion(clientData, 1);

    assertThatThrownBy(
            () ->
                ceremony.authenticate(
                    PasskeyCeremony.newChallenge(),
                    reg.attestedCredentialData(),
                    0L,
                    new PasskeyCeremony.Assertion(
                        authenticator.credentialId(),
                        sig.authenticatorData(),
                        clientData,
                        sig.signature())))
        .isInstanceOf(VerificationException.class);
  }

  @Test
  void assertionFromWrongOriginIsRejected() throws Exception {
    byte[] regChallenge = PasskeyCeremony.newChallenge();
    PasskeyCeremony.Registered reg =
        ceremony.register(
            regChallenge,
            authenticator.attestationObject(0),
            authenticator.clientData("webauthn.create", regChallenge, ORIGIN));
    byte[] challenge = PasskeyCeremony.newChallenge();
    byte[] clientData = authenticator.clientData("webauthn.get", challenge, "https://evil.test");
    SoftAuthenticator.Assertion sig = authenticator.assertion(clientData, 1);

    assertThatThrownBy(
            () ->
                ceremony.authenticate(
                    challenge,
                    reg.attestedCredentialData(),
                    0L,
                    new PasskeyCeremony.Assertion(
                        authenticator.credentialId(),
                        sig.authenticatorData(),
                        clientData,
                        sig.signature())))
        .isInstanceOf(VerificationException.class);
  }

  @Test
  void tamperedSignatureIsRejected() throws Exception {
    byte[] regChallenge = PasskeyCeremony.newChallenge();
    PasskeyCeremony.Registered reg =
        ceremony.register(
            regChallenge,
            authenticator.attestationObject(0),
            authenticator.clientData("webauthn.create", regChallenge, ORIGIN));
    byte[] challenge = PasskeyCeremony.newChallenge();
    byte[] clientData = authenticator.clientData("webauthn.get", challenge, ORIGIN);
    SoftAuthenticator.Assertion sig = authenticator.assertion(clientData, 1);
    byte[] badSig = sig.signature().clone();
    badSig[badSig.length - 1] ^= 0x01;

    assertThatThrownBy(
            () ->
                ceremony.authenticate(
                    challenge,
                    reg.attestedCredentialData(),
                    0L,
                    new PasskeyCeremony.Assertion(
                        authenticator.credentialId(), sig.authenticatorData(), clientData, badSig)))
        .isInstanceOf(VerificationException.class);
  }

  @Test
  void registrationWithWrongChallengeIsRejected() throws Exception {
    byte[] issued = PasskeyCeremony.newChallenge();
    byte[] clientData =
        authenticator.clientData("webauthn.create", PasskeyCeremony.newChallenge(), ORIGIN);

    assertThatThrownBy(
            () -> ceremony.register(issued, authenticator.attestationObject(0), clientData))
        .isInstanceOf(VerificationException.class);
  }
}
