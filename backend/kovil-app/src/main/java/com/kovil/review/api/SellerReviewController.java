package com.kovil.review.api;

import com.kovil.review.api.ReviewDtos.ReviewView;
import com.kovil.review.api.ReviewDtos.SellerReplyRequest;
import com.kovil.review.internal.ReviewReplyService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller replies, limited to products the caller sells. */
@RestController
@RequestMapping("/v1/seller/reviews")
public class SellerReviewController {

  private static final String REPLY_AUTHORITY =
      "hasAuthority('" + ReviewPermissions.SELLER_REPLY + "')";

  private final ReviewReplyService service;

  public SellerReviewController(ReviewReplyService service) {
    this.service = service;
  }

  @PutMapping("/{reviewId}/reply")
  @PreAuthorize(REPLY_AUTHORITY)
  public ReviewView reply(
      Authentication authentication,
      @PathVariable("reviewId") UUID reviewId,
      @Valid @RequestBody SellerReplyRequest request) {
    return service.reply(Actor.from(authentication).userId(), reviewId, request.body());
  }
}
