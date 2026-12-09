package com.kovil.notify.internal.email;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.api.EmailTemplateKey;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EmailRendererTest {

  private final EmailRenderer renderer = new EmailRenderer();

  @ParameterizedTest
  @ValueSource(strings = {"ko", "en", "zh-Hans", "vi"})
  void everyTemplateRendersWithoutLeftoverPlaceholders(String locale) {
    for (EmailTemplateKey key : EmailTemplateKey.values()) {
      EmailRenderer.Rendered mail = renderer.preview(key, locale);

      assertThat(mail.html()).as(key + " " + locale).doesNotContainPattern("\\{[a-zA-Z]+}");
      assertThat(mail.text()).as(key + " " + locale).doesNotContainPattern("\\{[a-zA-Z]+}");
    }
  }

  @Test
  void installGuideAppearsOnlyWhenRequestedAfterAlimtalkFailure() {
    Map<String, String> vars = Map.of("orderNo", "KV-1");

    String plain = renderer.render(EmailTemplateKey.ORDER_PLACED, "en", vars, null).text();
    String guided = renderer.render(EmailTemplateKey.ORDER_PLACED, "en", vars, null, true).text();

    assertThat(plain).doesNotContain(EmailRenderer.installGuide("en"));
    assertThat(guided).contains(EmailRenderer.installGuide("en"));
    assertThat(EmailRenderer.installGuide("ko")).contains("Kovil 앱");
  }

  @Test
  void variablesAreHtmlEscaped() {
    Map<String, String> vars = Map.of("orderNo", "<script>x</script>");

    EmailRenderer.Rendered mail = renderer.render(EmailTemplateKey.ORDER_PLACED, "en", vars, null);

    assertThat(mail.html()).doesNotContain("<script>").contains("&lt;script&gt;");
    assertThat(mail.text()).contains("<script>");
  }

  @Test
  void htmlIsAlwaysLight() {
    EmailRenderer.Rendered mail = renderer.preview(EmailTemplateKey.ORDER_SHIPPED, "ko");

    assertThat(mail.html())
        .contains("name=\"color-scheme\" content=\"light\"")
        .doesNotContain("prefers-color-scheme: dark");
  }

  @Test
  void chineseSimplifiedAndTraditionalResolveSeparately() {
    assertThat(renderer.preview(EmailTemplateKey.ORDER_PLACED, "zh-CN").subject())
        .isEqualTo("订单已接收");
    assertThat(renderer.preview(EmailTemplateKey.ORDER_PLACED, "zh-TW").subject())
        .isEqualTo("Order received");
  }

  @Test
  void unknownLocaleFallsBackToEnglish() {
    assertThat(renderer.preview(EmailTemplateKey.ORDER_PLACED, "fr-FR").subject())
        .isEqualTo("Order received");
    assertThat(renderer.preview(EmailTemplateKey.ORDER_PLACED, null).subject())
        .isEqualTo("Order received");
  }

  @Test
  void subjectIsSingleLine() {
    EmailRenderer.Rendered mail =
        renderer.render(
            EmailTemplateKey.MARKETING_NOTICE,
            "en",
            Map.of("headline", "a\r\nb", "body", "c"),
            "https://kovil.test/u");

    assertThat(mail.subject()).isEqualTo("[Ad] a b");
  }

  @Test
  void unsubscribeLinkAppearsInBothBodiesWhenGiven() {
    String link = "https://kovil.test/v1/notify/unsubscribe?token=1.abc";

    EmailRenderer.Rendered mail =
        renderer.render(EmailTemplateKey.MARKETING_NOTICE, "en", EmailRenderer.SAMPLE, link);

    assertThat(mail.html()).contains("href=\"" + link + "\"");
    assertThat(mail.text()).contains(link);
  }

  @Test
  void noUnsubscribeLinkForServiceMail() {
    EmailRenderer.Rendered mail = renderer.preview(EmailTemplateKey.PAYMENT_CONFIRMED, "en");

    assertThat(mail.html()).doesNotContain("unsubscribe");
  }
}
