package com.kovil.notify.internal;

import com.kovil.auth.api.AuthLinkSender;
import com.kovil.auth.api.EmailLinkPurpose;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Delivers auth links (verify address, reset password) through SES. Non-local profiles only. */
@Component
@Profile("!local")
class AuthLinkSenderAdapter implements AuthLinkSender {

  private final SesOtpMailer mailer;

  AuthLinkSenderAdapter(SesOtpMailer mailer) {
    this.mailer = mailer;
  }

  @Override
  public void send(EmailLinkPurpose purpose, String destination, String url) {
    switch (purpose) {
      case VERIFY_EMAIL ->
          mailer.sendText(
              destination,
              "[KOVIL] Verify your email",
              "Verify your email to finish signing up:\n"
                  + url
                  + "\n\nThe link works once and expires in 24 hours.");
      case RESET_PASSWORD ->
          mailer.sendText(
              destination,
              "[KOVIL] Reset your password",
              "Reset your password:\n"
                  + url
                  + "\n\nThe link works once and expires in 30 minutes. If you did not ask for"
                  + " this, ignore this email.");
    }
  }
}
