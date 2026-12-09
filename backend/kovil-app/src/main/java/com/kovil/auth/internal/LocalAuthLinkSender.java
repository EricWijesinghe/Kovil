package com.kovil.auth.internal;

import com.kovil.auth.api.AuthLinkSender;
import com.kovil.auth.api.EmailLinkPurpose;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Local-only sender. Logs the purpose and a masked destination; the link itself is never logged.
 */
@Component
@Profile("local")
class LocalAuthLinkSender implements AuthLinkSender {

  private static final Logger LOG = LoggerFactory.getLogger(LocalAuthLinkSender.class);

  @Override
  public void send(EmailLinkPurpose purpose, String destination, String url) {
    LOG.info("auth.link.sent purpose={} destination={}", purpose, LocalOtpSender.mask(destination));
  }
}
