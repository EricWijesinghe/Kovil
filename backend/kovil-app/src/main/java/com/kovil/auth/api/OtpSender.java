package com.kovil.auth.api;

/** Port: delivers a one-time code over SMS (SOLAPI) or email (SES). */
public interface OtpSender {

  void send(OtpChannel channel, String destination, String code);
}
