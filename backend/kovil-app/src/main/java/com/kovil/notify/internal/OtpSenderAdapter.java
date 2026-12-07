package com.kovil.notify.internal;

import com.kovil.auth.api.OtpChannel;
import com.kovil.auth.api.OtpSender;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Routes auth OTP delivery: PHONE to SOLAPI, EMAIL to SES. Non-local profiles only. */
@Component
@Profile("!local")
class OtpSenderAdapter implements OtpSender {

  private final SolapiSmsSender sms;
  private final SesOtpMailer mailer;

  OtpSenderAdapter(SolapiSmsSender sms, SesOtpMailer mailer) {
    this.sms = sms;
    this.mailer = mailer;
  }

  @Override
  public void send(OtpChannel channel, String destination, String code) {
    switch (channel) {
      case PHONE -> sms.send(destination, "[KOVIL] 인증번호는 " + code + " 입니다.");
      case EMAIL -> mailer.send(destination, code);
    }
  }
}
