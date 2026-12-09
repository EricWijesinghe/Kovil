package com.kovil.settlement.api;

import static com.kovil.shared.security.Permissions.SELLER_SETTLEMENT_READ;

import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.settlement.api.SettlementDtos.SettlementStatementView;
import com.kovil.settlement.internal.StatementCsv;
import com.kovil.settlement.internal.StatementPeriod;
import com.kovil.shared.security.Actor;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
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

  private final SellerSettlementQuery query;
  private final Clock clock;
  private final SellerAccessGuard access;

  SellerSettlementController(SellerSettlementQuery query, Clock clock, SellerAccessGuard access) {
    this.access = access;
    this.query = query;
    this.clock = clock;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public SettlementStatementView statement(
      Authentication authentication,
      @RequestParam(required = false) LocalDate from,
      @RequestParam(required = false) LocalDate to) {
    StatementPeriod period = StatementPeriod.resolve(from, to, clock);
    return query.statement(
        settlementSeller(authentication), period.from(), period.to(), LINE_LIMIT);
  }

  @GetMapping("/statement.csv")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<String> statementCsv(
      Authentication authentication,
      @RequestParam(required = false) LocalDate from,
      @RequestParam(required = false) LocalDate to) {
    StatementPeriod period = StatementPeriod.resolve(from, to, clock);
    SettlementStatementView view =
        query.statement(
            settlementSeller(authentication), period.from(), period.to(), Integer.MAX_VALUE);
    return ResponseEntity.ok()
        .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
        // Fixed filename: the period comes from request params and must not reach a header.
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"seller-settlement.csv\"")
        .body(StatementCsv.render(view));
  }

  /** Seller id whose statement the caller may read (seller:settlement:read); otherwise 403. */
  private long settlementSeller(Authentication authentication) {
    return access.requireSeller(Actor.from(authentication).userId(), SELLER_SETTLEMENT_READ);
  }
}
