package com.kovil.auth.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local-only mailer. Logs the purpose and a masked address; the link is never logged. */
@Component
@Profile("local")
class LocalAuthLinkMailer implements AuthLinkMailer {

  private static final Logger LOG = LoggerFactory.getLogger(LocalAuthLinkMailer.class);

  @Override
  public void send(AuthLinkPurpose purpose, String to, String link) {
    LOG.info("auth.link.sent purpose={} destination={}", purpose, LocalOtpSender.mask(to));
  }
}
