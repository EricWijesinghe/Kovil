package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.BALANCE_READ;

import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller notices: commission changes announced ahead of their effective date. */
@RestController
@RequestMapping("/v1/seller/notices")
public class SellerFeeNoticeController {

  private final SellerFeeNoticeQuery query;

  SellerFeeNoticeController(SellerFeeNoticeQuery query) {
    this.query = query;
  }

  @GetMapping("/fee-changes")
  @PreAuthorize("hasAuthority('" + BALANCE_READ + "')")
  public List<FeeNoticeView> feeChanges() {
    return query.upcoming();
  }
}
