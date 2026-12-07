package com.kovil.auth.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Local adapter for SOLAPI and SES. Logs the channel and a masked destination only. The code is
 * never logged. shortcut: no real provider until P3; the SOLAPI/SES HTTP adapters replace this
 * bean.
 */
@Component
class LocalOtpSender implements OtpSender {

  private static final Logger LOG = LoggerFactory.getLogger(LocalOtpSender.class);
  private static final int VISIBLE_TAIL = 4;

  @Override
  public void send(OtpChannel channel, String destination, String code) {
    LOG.info("otp.sent channel={} destination={}", channel, mask(destination));
  }

  static String mask(String destination) {
    if (destination.length() <= VISIBLE_TAIL) {
      return "****";
    }
    return "*".repeat(destination.length() - VISIBLE_TAIL)
        + destination.substring(destination.length() - VISIBLE_TAIL);
  }
}
