package com.kovil.auth.internal;

/** Purposes stored in auth_email_tokens.purpose. */
enum AuthLinkPurpose {
  EMAIL_VERIFY(
      "Confirm your KOVIL email", "Tap the link to confirm your email and finish signing up."),
  PASSWORD_RESET(
      "Reset your KOVIL password",
      "Tap the link to choose a new password. The link expires in 30 minutes.");

  private final String subject;
  private final String body;

  AuthLinkPurpose(String subject, String body) {
    this.subject = subject;
    this.body = body;
  }

  String subject() {
    return subject;
  }

  String body() {
    return body;
  }
}
