package com.kovil.fraud.api;

import static com.kovil.fraud.api.FraudPermissions.ASSESS;
import static com.kovil.fraud.api.FraudPermissions.REVIEW_READ;
import static com.kovil.fraud.api.FraudPermissions.REVIEW_WRITE;

import com.kovil.fraud.api.FraudDtos.AssessRequest;
import com.kovil.fraud.api.FraudDtos.AssessmentView;
import com.kovil.fraud.api.FraudDtos.DecisionRequest;
import com.kovil.fraud.api.FraudDtos.ReviewView;
import com.kovil.fraud.internal.ReviewService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff fraud tooling: manual assessment, review queue and decisions. */
@RestController
@RequestMapping("/v1/admin/fraud")
public class FraudController {

  private final FraudApi fraud;
  private final ReviewService reviews;

  public FraudController(FraudApi fraud, ReviewService reviews) {
    this.fraud = fraud;
    this.reviews = reviews;
  }

  @PostMapping("/assessments")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + ASSESS + "')")
  public AssessmentView assess(@RequestBody AssessRequest request) {
    return fraud.assess(request);
  }

  @GetMapping("/reviews")
  @PreAuthorize("hasAuthority('" + REVIEW_READ + "')")
  public List<ReviewView> reviews(@RequestParam(name = "status", required = false) String status) {
    return reviews.list(status);
  }

  @PostMapping("/reviews/{id}/decision")
  @PreAuthorize("hasAuthority('" + REVIEW_WRITE + "')")
  public ReviewView decide(
      @PathVariable UUID id,
      @RequestBody DecisionRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    return reviews.decide(id, request, jwt);
  }
}
