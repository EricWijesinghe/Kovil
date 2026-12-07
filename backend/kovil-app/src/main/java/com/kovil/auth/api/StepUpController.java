package com.kovil.auth.api;

import com.kovil.auth.internal.AuthDtos;
import com.kovil.auth.internal.StepUpService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Step-up re-auth for critical writes. Returns a 5 min token; the caller retries with it. */
@RestController
@RequestMapping("/v1/auth")
public class StepUpController {

  private final StepUpService stepUp;

  public StepUpController(StepUpService stepUp) {
    this.stepUp = stepUp;
  }

  @PostMapping("/step-up")
  @PreAuthorize("isAuthenticated()")
  public AuthDtos.StepUpToken issue(
      Authentication authentication, @Valid @RequestBody AuthDtos.StepUpRequest body) {
    return stepUp.issue(Actor.from(authentication), body.code());
  }
}
