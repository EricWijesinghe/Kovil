package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.BALANCE_READ;

import com.kovil.settlement.api.SettlementDtos.SettlementStatementView;
import com.kovil.settlement.internal.StatementCsv;
import com.kovil.shared.security.Actor;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Seller's settlement statement. Period defaults to the last 30 Seoul days, both ends inclusive. */
@RestController
@RequestMapping("/v1/seller/settlements")
public class SellerSettlementController {

  static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
  static final int DEFAULT_PERIOD_DAYS = 30;
  static final int LINE_LIMIT = 200;

  private final SellerSettlementQuery query;
  private final Clock clock;

  SellerSettlementController(SellerSettlementQuery query, Clock clock) {
    this.query = query;
    this.clock = clock;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + BALANCE_READ + "')")
  public SettlementStatementView statement(
      Authentication authentication,
      @RequestParam(required = false) LocalDate from,
      @RequestParam(required = false) LocalDate to) {
    LocalDate[] period = period(from, to);
    return query.statement(
        Actor.from(authentication).userId(), period[0], period[1], LINE_LIMIT);
  }

  @GetMapping("/statement.csv")
  @PreAuthorize("hasAuthority('" + BALANCE_READ + "')")
  public ResponseEntity<String> statementCsv(
      Authentication authentication,
      @RequestParam(required = false) LocalDate from,
      @RequestParam(required = false) LocalDate to) {
    LocalDate[] period = period(from, to);
    SettlementStatementView view =
        query.statement(
            Actor.from(authentication).userId(), period[0], period[1], Integer.MAX_VALUE);
    String filename = "settlement-" + period[0] + "-" + period[1] + ".csv";
    return ResponseEntity.ok()
        .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
        .body(StatementCsv.render(view));
  }

  private LocalDate[] period(LocalDate from, LocalDate to) {
    LocalDate end = to != null ? to : LocalDate.now(clock.withZone(SEOUL));
    LocalDate start = from != null ? from : end.minusDays(DEFAULT_PERIOD_DAYS - 1L);
    return new LocalDate[] {start, end};
  }
}
