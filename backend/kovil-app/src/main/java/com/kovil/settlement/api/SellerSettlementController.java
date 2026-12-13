package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.BALANCE_READ;
import static com.kovil.shared.security.Permissions.SELLER_SETTLEMENT_READ;

import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.rbac.api.SellerStaffGuards;
import com.kovil.settlement.api.SettlementDtos.FeeNoticeView;
import com.kovil.settlement.api.SettlementDtos.SettlementStatementView;
import com.kovil.settlement.internal.StatementCsv;
import com.kovil.settlement.internal.StatementPeriod;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seller's settlement statement. Period defaults to the last 30 Seoul days, both ends inclusive.
 */
@RestController
@RequestMapping("/v1/seller/settlements")
public class SellerSettlementController {

  static final int LINE_LIMIT = 200;

  private static final String READ =
      "hasAuthority('" + BALANCE_READ + "') or " + SellerStaffGuards.SETTLEMENT;

  private final SellerSettlementQuery query;
  private final Clock clock;
  private final SellerAccessGuard guard;

  SellerSettlementController(SellerSettlementQuery query, Clock clock, SellerAccessGuard guard) {
    this.query = query;
    this.clock = clock;
    this.guard = guard;
  }

  @GetMapping
  @PreAuthorize(READ)
  public SettlementStatementView statement(
      Authentication authentication,
      @RequestParam(required = false) LocalDate from,
      @RequestParam(required = false) LocalDate to) {
    StatementPeriod period = StatementPeriod.resolve(from, to, clock);
    return query.statement(
        guard.actingSeller(authentication, SELLER_SETTLEMENT_READ),
        period.from(),
        period.to(),
        LINE_LIMIT);
  }

  /**
   * Upcoming and recent commission or payment fee changes, for the seller notices screen (S-34).
   */
  @GetMapping("/fee-notices")
  @PreAuthorize(READ)
  public List<FeeNoticeView> feeNotices() {
    return query.feeNotices(clock.instant());
  }

  @GetMapping("/statement.csv")
  @PreAuthorize(READ)
  public ResponseEntity<String> statementCsv(
      Authentication authentication,
      @RequestParam(required = false) LocalDate from,
      @RequestParam(required = false) LocalDate to) {
    StatementPeriod period = StatementPeriod.resolve(from, to, clock);
    SettlementStatementView view =
        query.statement(
            guard.actingSeller(authentication, SELLER_SETTLEMENT_READ),
            period.from(),
            period.to(),
            Integer.MAX_VALUE);
    return ResponseEntity.ok()
        .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
        // Fixed filename: the period comes from request params and must not reach a header.
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"seller-settlement.csv\"")
        .body(StatementCsv.render(view));
  }
}
