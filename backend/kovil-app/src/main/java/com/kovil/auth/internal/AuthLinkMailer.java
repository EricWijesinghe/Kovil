package com.kovil.auth.internal;

/** Delivers a one-time account link (email verification or password reset) by email. */
interface AuthLinkMailer {

  /** The raw link leaves the server only through this call. */
  void send(AuthLinkPurpose purpose, String to, String link);
}
