package com.kovil.auth.internal;

import com.kovil.auth.api.OtpChannel;
import com.kovil.auth.api.OtpSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Local-only sender. Logs the channel and a masked destination; the code is never logged. */
@Component
@Profile("local")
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
