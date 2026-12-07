package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.kovil.auth.api.OtpChannel;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;

class OtpSenderAdapterTest {

  private final SolapiSmsSender sms = mock(SolapiSmsSender.class);
  private final SesOtpMailer mailer = mock(SesOtpMailer.class);
  private final OtpSenderAdapter adapter = new OtpSenderAdapter(sms, mailer);

  @Test
  void phoneGoesToSms() {
    adapter.send(OtpChannel.PHONE, "+821012345678", "123456");

    verify(sms).send("+821012345678", "[KOVIL] 인증번호는 123456 입니다.");
    verifyNoInteractions(mailer);
  }

  @Test
  void emailGoesToSes() {
    adapter.send(OtpChannel.EMAIL, "buyer@example.com", "123456");

    verify(mailer).send("buyer@example.com", "123456");
    verifyNoInteractions(sms);
  }

  @Test
  void providerAdapterIsNeverActiveOnLocalProfile() {
    assertThat(OtpSenderAdapter.class.getAnnotation(Profile.class).value())
        .containsExactly("!local");
  }
}
