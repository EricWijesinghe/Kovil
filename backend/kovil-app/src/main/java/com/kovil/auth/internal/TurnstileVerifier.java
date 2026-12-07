package com.kovil.auth.internal;

/** Port: Cloudflare Turnstile server-side verification on signup, OTP send and staff challenge. */
interface TurnstileVerifier {

  /**
   * @throws com.kovil.shared.web.ApiException TURNSTILE_FAILED (403) when the token is rejected
   */
  void verify(String token, String ip);
}
