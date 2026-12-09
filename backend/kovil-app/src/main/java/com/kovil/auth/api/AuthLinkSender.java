package com.kovil.auth.api;

/** Port: delivers a single-use account link (verify address, reset password) by email. */
public interface AuthLinkSender {

  void send(EmailLinkPurpose purpose, String destination, String url);
}
