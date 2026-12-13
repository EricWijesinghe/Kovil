package com.kovil.review.api;

import com.kovil.review.api.ReviewDtos.AppealRequest;
import com.kovil.review.api.ReviewDtos.ReportRequest;
import com.kovil.review.internal.ReviewEngagementService;
import com.kovil.review.internal.ReviewHoldService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Helpful votes and abuse reports on other buyers' reviews. */
@RestController
@RequestMapping("/v1/reviews/{reviewId}")
public class ReviewEngagementController {

  private static final String WRITE_AUTHORITY = "hasAuthority('" + ReviewPermissions.WRITE + "')";

  private final ReviewEngagementService service;
  private final ReviewHoldService holds;

  public ReviewEngagementController(ReviewEngagementService service, ReviewHoldService holds) {
    this.service = service;
    this.holds = holds;
  }

  @PutMapping("/helpful")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(WRITE_AUTHORITY)
  public void vote(Authentication authentication, @PathVariable("reviewId") UUID reviewId) {
    service.vote(Actor.from(authentication).userId(), reviewId);
  }

  @DeleteMapping("/helpful")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(WRITE_AUTHORITY)
  public void unvote(Authentication authentication, @PathVariable("reviewId") UUID reviewId) {
    service.unvote(Actor.from(authentication).userId(), reviewId);
  }

  @PostMapping("/reports")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(WRITE_AUTHORITY)
  public void report(
      Authentication authentication,
      @PathVariable("reviewId") UUID reviewId,
      @Valid @RequestBody ReportRequest request) {
    service.report(Actor.from(authentication).userId(), reviewId, request);
  }

  /** The author may appeal once while their review is held for a report. */
  @PostMapping("/appeal")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(WRITE_AUTHORITY)
  public void appeal(
      Authentication authentication,
      @PathVariable("reviewId") UUID reviewId,
      @Valid @RequestBody AppealRequest request) {
    holds.appeal(Actor.from(authentication).userId(), reviewId, request.body());
  }
}
