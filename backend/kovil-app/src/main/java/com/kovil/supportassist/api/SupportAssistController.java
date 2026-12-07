package com.kovil.supportassist.api;

import com.kovil.shared.security.Actor;
import com.kovil.supportassist.api.SupportAssistDtos.Answer;
import com.kovil.supportassist.api.SupportAssistDtos.AskRequest;
import com.kovil.supportassist.api.SupportAssistDtos.ConsentRequest;
import com.kovil.supportassist.api.SupportAssistDtos.ConsentStatus;
import com.kovil.supportassist.internal.ConsentService;
import com.kovil.supportassist.internal.SupportAssistService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Consent record and chat turns. Every endpoint requires the customer assistant permission. */
@RestController
@RequestMapping("/v1/support/assistant")
public class SupportAssistController {

  private static final String USE = "hasAuthority('" + SupportAssistPermissions.USE + "')";

  private final ConsentService consent;
  private final SupportAssistService assistant;

  public SupportAssistController(ConsentService consent, SupportAssistService assistant) {
    this.consent = consent;
    this.assistant = assistant;
  }

  @GetMapping("/consent")
  @PreAuthorize(USE)
  public ConsentStatus consentStatus(Authentication authentication) {
    return consent.status(Actor.from(authentication).userId());
  }

  @PostMapping("/consent")
  @PreAuthorize(USE)
  public ConsentStatus accept(Authentication authentication, @RequestBody ConsentRequest body) {
    return consent.accept(
        Actor.from(authentication).userId(), body == null ? null : body.version());
  }

  @PostMapping("/messages")
  @PreAuthorize(USE)
  public Answer ask(Authentication authentication, @RequestBody AskRequest body) {
    return assistant.ask(Actor.from(authentication), body);
  }
}
