package com.kovil.auth.internal;

/** Port: delivers a one-time code over SMS (SOLAPI) or email (SES). */
interface OtpSender {

  void send(OtpChannel channel, String destination, String code);
}
