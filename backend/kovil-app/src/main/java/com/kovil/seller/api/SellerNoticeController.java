package com.kovil.seller.api;

import com.kovil.seller.api.SellerNoticeDtos.NoticeView;
import com.kovil.seller.api.SellerNoticeDtos.PenaltyStatus;
import com.kovil.seller.internal.SellerPenaltyService;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller notices (commission changes, policy) and the seller's own warning history. */
@RestController
@RequestMapping("/v1/seller")
public class SellerNoticeController {

  private static final String READ = "hasAuthority('" + SellerPermissions.NOTICE_READ + "')";

  private final SellerPenaltyService service;
  private final Clock clock;

  public SellerNoticeController(SellerPenaltyService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @GetMapping("/notices")
  @PreAuthorize(READ)
  public List<NoticeView> notices() {
    return service.notices();
  }

  @GetMapping("/penalties")
  @PreAuthorize(READ)
  public PenaltyStatus penalties(Authentication authentication) {
    return service.status(Actor.from(authentication).userId(), clock.instant());
  }
}
