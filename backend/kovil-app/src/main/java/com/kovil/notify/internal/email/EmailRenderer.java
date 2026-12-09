package com.kovil.notify.internal.email;

import com.kovil.notify.api.EmailTemplateKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Renders a template to subject, HTML and plain text. HTML is inline-styled and dark-mode aware
 * (color-scheme meta plus prefers-color-scheme override). Variables are HTML-escaped.
 */
@Component
public class EmailRenderer {

  /** Sample values for staff preview. Keys not used by a template are ignored. */
  static final Map<String, String> SAMPLE =
      Map.ofEntries(
          Map.entry("code", "123456"),
          Map.entry("minutes", "5"),
          Map.entry("orderNo", "KV-20261208-0001"),
          Map.entry("method", "Visa"),
          Map.entry("amount", "1,250,000"),
          Map.entry("bank", "NH"),
          Map.entry("account", "301-0000-0000-00"),
          Map.entry("dueAt", "2026-12-10 23:59"),
          Map.entry("trackingNo", "1234567890"),
          Map.entry("returnNo", "RT-0001"),
          Map.entry("status", "Received at warehouse"),
          Map.entry("period", "2026-11"),
          Map.entry("payoutAmount", "980,000"),
          Map.entry("deletionDate", "2026-12-31"),
          Map.entry("headline", "Winter sale"),
          Map.entry("body", "Up to 40 percent off selected items."));

  /** Result of rendering. {@code subject} is single-line and not escaped. */
  public record Rendered(String subject, String html, String text) {}

  public Rendered render(
      EmailTemplateKey key, String locale, Map<String, String> vars, String unsubscribeUrl) {
    return render(key, locale, vars, unsubscribeUrl, false);
  }

  /**
   * {@code installGuide} adds the app install paragraph. Set it on the email that follows a failed
   * AlimTalk, since the reader may not have KakaoTalk (spec 고-20).
   */
  public Rendered render(
      EmailTemplateKey key,
      String locale,
      Map<String, String> vars,
      String unsubscribeUrl,
      boolean installGuide) {
    LocaleCopy copy = EmailLocale.copyFor(locale);
    EmailCopy template = copy.templates().get(key);
    String subject = oneLine(fill(template.subject(), vars));
    String heading = fill(template.heading(), vars);
    List<String> paragraphs = template.paragraphs().stream().map(p -> fill(p, vars)).toList();
    if (installGuide) {
      paragraphs = new ArrayList<>(paragraphs);
      paragraphs.add(installGuide(locale));
    }
    String html =
        layout(
            EmailLocale.language(locale),
            escape(subject),
            escape(heading),
            paragraphs.stream().map(EmailRenderer::escape).toList(),
            copy,
            unsubscribeUrl);
    return new Rendered(subject, html, plainText(heading, paragraphs, copy, unsubscribeUrl));
  }

  /** Plain sentence for the app install prompt, in the language the mail is written in. */
  public static String installGuide(String locale) {
    return EmailLocale.language(locale).equals(EmailLocale.KO)
        ? "Kovil 앱을 설치하시면 주문 상황을 한곳에서 확인하고 알림도 더 빨리 받으실 수 있습니다."
        : "Install the Kovil app to follow this order in one place and get updates faster.";
  }

  public Rendered preview(EmailTemplateKey key, String locale) {
    return render(key, locale, SAMPLE, null);
  }

  static String fill(String text, Map<String, String> vars) {
    String out = text;
    for (Map.Entry<String, String> entry : vars.entrySet()) {
      String value = entry.getValue() == null ? "" : entry.getValue();
      out = out.replace("{" + entry.getKey() + "}", value);
    }
    return out;
  }

  static String escape(String value) {
    return value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;");
  }

  private static String oneLine(String value) {
    return value.replaceAll("[\\r\\n]+", " ").trim();
  }

  private static String layout(
      String lang,
      String escapedSubject,
      String escapedHeading,
      List<String> escapedParagraphs,
      LocaleCopy copy,
      String unsubscribeUrl) {
    StringBuilder body = new StringBuilder();
    for (String p : escapedParagraphs) {
      body.append("<p style=\"margin:0 0 12px;white-space:pre-line;\">").append(p).append("</p>");
    }
    String unsubscribe =
        unsubscribeUrl == null
            ? ""
            : " <a href=\""
                + escape(unsubscribeUrl)
                + "\" style=\"color:#8e8e93;\">"
                + copy.unsubscribe()
                + "</a>";
    return HTML_HEAD.formatted(lang, escapedSubject, STYLE)
        + "<h1 style=\"margin:0 0 16px;font-size:20px;line-height:1.3;\">"
        + escapedHeading
        + "</h1>"
        + body
        + HTML_FOOT.formatted(copy.footer(), unsubscribe);
  }

  private static String plainText(
      String heading, List<String> paragraphs, LocaleCopy copy, String unsubscribeUrl) {
    StringBuilder sb = new StringBuilder(heading).append("\n\n");
    paragraphs.forEach(p -> sb.append(p).append("\n\n"));
    sb.append(copy.footer());
    if (unsubscribeUrl != null) {
      sb.append("\n").append(copy.unsubscribe()).append(": ").append(unsubscribeUrl);
    }
    return sb.toString();
  }

  private static final String STYLE =
      "body,table,td{font-family:-apple-system,BlinkMacSystemFont,'Apple SD Gothic Neo',"
          + "'Noto Sans KR','Noto Sans SC','Noto Sans Vietnamese',Roboto,Arial,sans-serif}";

  private static final String HTML_HEAD =
      "<!DOCTYPE html><html lang=\"%s\"><head><meta charset=\"utf-8\">"
          + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
          + "<meta name=\"color-scheme\" content=\"light\">"
          + "<meta name=\"supported-color-schemes\" content=\"light\">"
          + "<title>%s</title><style>%s</style></head>"
          + "<body style=\"margin:0;padding:0;background:#ffffff;\" class=\"bg\">"
          + "<table role=\"presentation\" width=\"100%%\" cellpadding=\"0\" cellspacing=\"0\""
          + " style=\"background:#ffffff;\" class=\"bg\"><tr><td align=\"center\""
          + " style=\"padding:24px 12px;\"><table role=\"presentation\" width=\"100%%\""
          + " style=\"max-width:560px;background:#ffffff;border-radius:12px;\" class=\"card\">"
          + "<tr><td class=\"txt\" style=\"padding:32px 28px;font-size:16px;line-height:1.6;"
          + "color:#1c1c1e;\">";

  private static final String HTML_FOOT =
      "</td></tr></table><p class=\"muted\" style=\"margin:16px 0 0;font-size:12px;"
          + "line-height:1.5;color:#8e8e93;text-align:center;\">%s%s</p>"
          + "</td></tr></table></body></html>";
}
