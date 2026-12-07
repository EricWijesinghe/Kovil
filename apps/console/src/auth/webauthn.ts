import type { PasskeyRequestJson } from "../api/types";

const b64urlToBytes = (s: string): Uint8Array<ArrayBuffer> => {
  const padded = s.replace(/-/g, "+").replace(/_/g, "/").padEnd(Math.ceil(s.length / 4) * 4, "=");
  return Uint8Array.from(atob(padded), (c) => c.charCodeAt(0));
};

const bytesToB64url = (buf: ArrayBuffer): string => {
  const bin = String.fromCharCode(...new Uint8Array(buf));
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
};

/** Runs a WebAuthn assertion for the server challenge and returns a JSON-safe credential. */
export async function getPasskeyAssertion(opts: PasskeyRequestJson): Promise<unknown> {
  if (typeof navigator === "undefined" || !navigator.credentials) throw new Error("WEBAUTHN_UNAVAILABLE");
  const cred = (await navigator.credentials.get({
    publicKey: {
      challenge: b64urlToBytes(opts.challenge),
      ...(opts.rpId ? { rpId: opts.rpId } : {}),
      ...(opts.timeout ? { timeout: opts.timeout } : {}),
      userVerification: opts.userVerification ?? "required",
      allowCredentials: (opts.allowCredentials ?? []).map((c) => ({ type: c.type, id: b64urlToBytes(c.id) })),
    },
  })) as PublicKeyCredential | null;
  if (!cred) throw new Error("PASSKEY_CANCELLED");
  const r = cred.response as AuthenticatorAssertionResponse;
  return {
    id: cred.id,
    rawId: bytesToB64url(cred.rawId),
    type: cred.type,
    response: {
      clientDataJSON: bytesToB64url(r.clientDataJSON),
      authenticatorData: bytesToB64url(r.authenticatorData),
      signature: bytesToB64url(r.signature),
      userHandle: r.userHandle ? bytesToB64url(r.userHandle) : null,
    },
  };
}

export interface PasskeyRegistrationOptions {
  challengeId: string;
  challenge: string;
  rpId: string;
  userId: string;
  displayName: string;
}

/** Creates a discoverable passkey for the signed-in account and returns the credential JSON. */
export async function createPasskey(opts: PasskeyRegistrationOptions): Promise<unknown> {
  if (typeof navigator === "undefined" || !navigator.credentials) throw new Error("WEBAUTHN_UNAVAILABLE");
  const cred = (await navigator.credentials.create({
    publicKey: {
      challenge: b64urlToBytes(opts.challenge),
      rp: { id: opts.rpId, name: "KOVIL" },
      user: { id: b64urlToBytes(opts.userId), name: opts.displayName, displayName: opts.displayName },
      pubKeyCredParams: [
        { type: "public-key", alg: -7 },
        { type: "public-key", alg: -257 },
      ],
      authenticatorSelection: { residentKey: "required", userVerification: "required" },
      attestation: "none",
    },
  })) as PublicKeyCredential | null;
  if (!cred) throw new Error("PASSKEY_CANCELLED");
  const r = cred.response as AuthenticatorAttestationResponse;
  return {
    id: cred.id,
    response: {
      clientDataJSON: bytesToB64url(r.clientDataJSON),
      attestationObject: bytesToB64url(r.attestationObject),
    },
  };
}
