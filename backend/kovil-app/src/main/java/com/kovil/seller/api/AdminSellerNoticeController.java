package com.kovil.seller.api;

import com.kovil.seller.api.SellerNoticeDtos.CommissionNoticeRequest;
import com.kovil.seller.api.SellerNoticeDtos.NoticeView;
import com.kovil.seller.internal.SellerPenaltyService;
import jakarta.validation.Valid;
import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Admin: announce a commission change to every seller, at least 30 days ahead (S-34). */
@RestController
@RequestMapping("/v1/admin/seller-notices")
public class AdminSellerNoticeController {

  private final SellerPenaltyService service;
  private final Clock clock;

  public AdminSellerNoticeController(SellerPenaltyService service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  @PostMapping("/commission")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + SellerPermissions.NOTICE_WRITE + "')")
  public NoticeView commission(@Valid @RequestBody CommissionNoticeRequest request) {
    return service.publishCommission(request.ratePercent(), request.effectiveAt(), clock.instant());
  }
}
