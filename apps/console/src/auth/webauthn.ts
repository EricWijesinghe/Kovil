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
