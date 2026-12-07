package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.api.NotifyChannel;
import com.kovil.notify.api.Outbound;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class MimeMessagesTest {

  @Test
  void marketingMailCarriesOneClickHeaders() {
    Outbound mail =
        new Outbound(
            NotifyChannel.EMAIL,
            "buyer@example.com",
            "Sale",
            "text",
            null,
            null,
            "<p>html</p>",
            "https://kovil.test/v1/notify/unsubscribe?token=1.x");

    String raw = MimeMessages.build("no-reply@kovil.test", mail);

    assertThat(raw)
        .contains("List-Unsubscribe: <https://kovil.test/v1/notify/unsubscribe?token=1.x>")
        .contains("List-Unsubscribe-Post: List-Unsubscribe=One-Click")
        .contains("multipart/alternative")
        .contains("text/html; charset=UTF-8");
  }

  @Test
  void headerValuesCannotInjectLines() {
    Outbound mail = Outbound.plain(NotifyChannel.EMAIL, "a@b.c\r\nBcc: x@y.z", "Hi", "body");

    String raw = MimeMessages.build("from@kovil.test", mail);

    assertThat(raw).doesNotContain("\r\nBcc:");
  }

  @Test
  void koreanSubjectIsEncodedAndBodyIsBase64() {
    Outbound mail = Outbound.plain(NotifyChannel.EMAIL, "a@b.c", "결제 완료", "본문");

    String raw = MimeMessages.build("from@kovil.test", mail);

    String encoded =
        Base64.getEncoder()
            .encodeToString("결제 완료".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    assertThat(raw).contains("Subject: =?UTF-8?B?" + encoded + "?=");
    assertThat(raw)
        .contains(
            Base64.getMimeEncoder()
                .encodeToString("본문".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  }
}
