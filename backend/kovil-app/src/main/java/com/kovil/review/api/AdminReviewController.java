package com.kovil.review.api;

import com.kovil.review.api.ReviewDtos.ModerationRequest;
import com.kovil.review.api.ReviewDtos.ReportView;
import com.kovil.review.api.ReviewDtos.ResolveReportRequest;
import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.review.internal.ReviewModerationService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff moderation of reviews and the abuse-report queue. */
@RestController
@RequestMapping("/v1/admin")
public class AdminReviewController {

  private static final String MODERATE_AUTHORITY =
      "hasAuthority('" + ReviewPermissions.MODERATE + "')";

  private final ReviewModerationService service;

  public AdminReviewController(ReviewModerationService service) {
    this.service = service;
  }

  @GetMapping("/review-reports")
  @PreAuthorize(MODERATE_AUTHORITY)
  public CursorPage<ReportView> openReports(
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.openReports(cursor, limit);
  }

  @PutMapping("/reviews/{reviewId}/moderation")
  @PreAuthorize(MODERATE_AUTHORITY)
  public ReviewView moderate(
      Authentication authentication,
      @PathVariable("reviewId") UUID reviewId,
      @Valid @RequestBody ModerationRequest request) {
    return service.moderate(Actor.from(authentication), reviewId, request);
  }

  @PostMapping("/review-reports/{reportId}/resolve")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MODERATE_AUTHORITY)
  public void resolve(
      Authentication authentication,
      @PathVariable("reportId") UUID reportId,
      @Valid @RequestBody ResolveReportRequest request) {
    service.resolve(Actor.from(authentication), reportId, request.action());
  }
}
