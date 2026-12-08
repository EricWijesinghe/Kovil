package com.kovil.fraud.internal;

import com.kovil.fraud.api.FraudDtos.DecisionRequest;
import com.kovil.fraud.api.FraudDtos.ReviewView;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Principals;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff review queue: list open or decided items and record APPROVE or BLOCK. */
@Service(
    "fraudReviewService") // bean name: com.kovil.review.internal.ReviewService owns "reviewService"
public class ReviewService {

  private static final int LIMIT = 100;
  private static final int MAX_NOTE = 500;
  private static final Map<String, String> DECISIONS =
      Map.of("APPROVE", "APPROVED", "BLOCK", "BLOCKED");
  private static final List<String> STATUSES = List.of("OPEN", "APPROVED", "BLOCKED");

  private final FraudRepository repo;

  public ReviewService(FraudRepository repo) {
    this.repo = repo;
  }

  @Transactional(readOnly = true)
  public List<ReviewView> list(String status) {
    if (status != null && !STATUSES.contains(status)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "unknown status");
    }
    return repo.listReviews(status, LIMIT);
  }

  @Transactional
  public ReviewView decide(UUID id, DecisionRequest req, Jwt jwt) {
    String status = req.decision() == null ? null : DECISIONS.get(req.decision());
    if (status == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "decision must be APPROVE or BLOCK");
    }
    if (req.note() != null && req.note().length() > MAX_NOTE) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "note is too long");
    }
    ReviewView current =
        repo.review(id).orElseThrow(() -> ProblemException.notFound("review not found"));
    if (!"OPEN".equals(current.status())) {
      throw ProblemException.conflict(
          ProblemException.ILLEGAL_TRANSITION, "review already decided");
    }
    if (repo.decide(id, status, Principals.publicId(jwt), req.note()) == 0) {
      throw ProblemException.conflict(
          ProblemException.ILLEGAL_TRANSITION, "review already decided");
    }
    return repo.review(id).orElseThrow(() -> ProblemException.notFound("review not found"));
  }
}
