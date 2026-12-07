package com.kovil.review.api;

import com.kovil.review.api.ReviewDtos.ReviewRequest;
import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.review.internal.ReviewService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.CursorPage;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own reviews. Other users' review ids answer 404. */
@RestController
@RequestMapping("/v1")
public class ReviewController {

  private static final String WRITE_AUTHORITY = "hasAuthority('" + ReviewPermissions.WRITE + "')";

  private final ReviewService service;

  public ReviewController(ReviewService service) {
    this.service = service;
  }

  @PostMapping("/products/{productId}/reviews")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(WRITE_AUTHORITY)
  public ReviewView create(
      Authentication authentication,
      @PathVariable("productId") UUID productId,
      @Valid @RequestBody ReviewRequest request) {
    return service.create(Actor.from(authentication).userId(), productId, request);
  }

  @GetMapping("/me/reviews")
  @PreAuthorize(WRITE_AUTHORITY)
  public CursorPage<ReviewView> mine(
      Authentication authentication,
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    return service.listMine(Actor.from(authentication).userId(), cursor, limit);
  }

  @PutMapping("/me/reviews/{reviewId}")
  @PreAuthorize(WRITE_AUTHORITY)
  public ReviewView update(
      Authentication authentication,
      @PathVariable("reviewId") UUID reviewId,
      @Valid @RequestBody ReviewRequest request) {
    return service.update(Actor.from(authentication).userId(), reviewId, request);
  }

  @DeleteMapping("/me/reviews/{reviewId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(WRITE_AUTHORITY)
  public void delete(Authentication authentication, @PathVariable("reviewId") UUID reviewId) {
    service.delete(Actor.from(authentication).userId(), reviewId);
  }
}
