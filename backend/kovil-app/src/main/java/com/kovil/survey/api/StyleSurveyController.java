package com.kovil.survey.api;

import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import com.kovil.survey.api.SurveyDtos.StyleSurveyRequest;
import com.kovil.survey.api.SurveyDtos.StyleSurveyStatus;
import com.kovil.survey.api.SurveyDtos.SubmitResult;
import com.kovil.survey.internal.SurveyService;
import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own style survey. Only the caller's data is reachable. */
@RestController
@RequestMapping("/v1/me/style-survey")
public class StyleSurveyController {

  private static final String USE_AUTHORITY = "hasAuthority('" + SurveyPermissions.USE + "')";
  private static final RateRule SUBMIT_RULE =
      new RateRule("survey.submit", 20, Duration.ofMinutes(10));

  private final SurveyService surveys;
  private final RateLimiter limiter;

  public StyleSurveyController(SurveyService surveys, RateLimiter limiter) {
    this.surveys = surveys;
    this.limiter = limiter;
  }

  @GetMapping
  @PreAuthorize(USE_AUTHORITY)
  public StyleSurveyStatus status(Authentication authentication) {
    return surveys.status(Actor.from(authentication).userId());
  }

  @PostMapping
  @PreAuthorize(USE_AUTHORITY)
  public SubmitResult submit(Authentication authentication, @RequestBody StyleSurveyRequest body) {
    long userId = Actor.from(authentication).userId();
    limiter.consume("survey.submit:" + userId, SUBMIT_RULE);
    return surveys.submit(userId, body);
  }

  /** The member chose Skip. Home and My keep the quiz band until the survey is completed (C-14). */
  @PostMapping("/skip")
  @PreAuthorize(USE_AUTHORITY)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void skip(Authentication authentication) {
    long userId = Actor.from(authentication).userId();
    limiter.consume("survey.skip:" + userId, SUBMIT_RULE);
    surveys.skip(userId);
  }
}
