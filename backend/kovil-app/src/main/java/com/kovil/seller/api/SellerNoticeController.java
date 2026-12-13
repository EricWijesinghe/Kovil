package com.kovil.seller.api;

import com.kovil.seller.api.SellerNoticeDtos.SellerNotices;
import com.kovil.seller.internal.SellerNoticeService;
import com.kovil.shared.security.Actor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller 공지: upcoming fee changes and the caller's own warnings (S-31, S-34). */
@RestController
@RequestMapping("/v1/seller/notices")
public class SellerNoticeController {

  private final SellerNoticeService service;

  public SellerNoticeController(SellerNoticeService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + SellerPermissions.STORE_READ + "')")
  public SellerNotices notices(Authentication authentication) {
    return service.forSeller(Actor.from(authentication).userId());
  }
}
