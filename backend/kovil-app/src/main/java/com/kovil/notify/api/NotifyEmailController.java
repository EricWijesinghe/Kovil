package com.kovil.notify.api;

import com.kovil.notify.internal.SesEventHandler;
import com.kovil.notify.internal.UnsubscribeService;
import com.kovil.notify.internal.email.EmailRenderer;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public one-click unsubscribe (RFC 8058) and SES/SNS event intake, plus the staff template
 * preview. Public routes must be listed in the auth filter chain (see docs/wiring/email.md).
 */
@RestController
@RequestMapping("/v1")
public class NotifyEmailController {

  private final UnsubscribeService unsubscribe;
  private final SesEventHandler sesEvents;
  private final EmailRenderer renderer;

  public NotifyEmailController(
      UnsubscribeService unsubscribe, SesEventHandler sesEvents, EmailRenderer renderer) {
    this.unsubscribe = unsubscribe;
    this.sesEvents = sesEvents;
    this.renderer = renderer;
  }

  /** Mail clients POST {@code List-Unsubscribe=One-Click}; the signed token is the authority. */
  @PostMapping("/notify/unsubscribe")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> unsubscribe(@RequestParam("token") String token) {
    unsubscribe.oneClick(token);
    return ResponseEntity.ok().build();
  }

  @PostMapping("/notify/ses/events")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> sesEvents(
      @RequestParam("token") String token,
      @RequestHeader(value = "x-amz-sns-message-type", required = false) String messageType,
      @RequestBody String body) {
    sesEvents.handle(token, messageType, body);
    return ResponseEntity.ok().build();
  }

  @GetMapping("/admin/notify/email-templates/{key}/preview")
  @PreAuthorize("hasAuthority('" + NotifyPermissions.TEMPLATE_PREVIEW + "')")
  public EmailPreview preview(
      @PathVariable("key") String key,
      @RequestParam(value = "locale", defaultValue = "en") String locale) {
    EmailTemplateKey parsed = EmailTemplateKey.parse(key);
    EmailRenderer.Rendered mail = renderer.preview(parsed, locale);
    return new EmailPreview(
        parsed.name(), parsed.version(), locale, mail.subject(), mail.html(), mail.text());
  }

  /** Staff preview with sample variables. HTML is returned as data for a sandboxed frame. */
  public record EmailPreview(
      String key, int version, String locale, String subject, String html, String text) {}
}
