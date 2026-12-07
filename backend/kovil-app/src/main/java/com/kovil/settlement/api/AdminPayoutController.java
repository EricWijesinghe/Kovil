package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.PAYOUT_APPROVE;
import static com.kovil.settlement.api.SettlementPermissions.PAYOUT_PROPOSE;

import com.kovil.settlement.api.SettlementDtos.BatchView;
import com.kovil.settlement.api.SettlementDtos.PayoutView;
import com.kovil.settlement.api.SettlementDtos.ProposeRequest;
import com.kovil.settlement.internal.PayoutBatchService;
import com.kovil.settlement.internal.PayoutService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Two-step payouts: STAFF or ADMIN proposes, ADMIN approves. The proposer cannot approve. */
@RestController
@RequestMapping("/v1/admin/payouts")
public class AdminPayoutController {

  private static final String PROPOSE = "hasAuthority('" + PAYOUT_PROPOSE + "')";
  private static final String APPROVE = "hasAuthority('" + PAYOUT_APPROVE + "')";

  private final PayoutService payouts;
  private final PayoutBatchService batches;

  AdminPayoutController(PayoutService payouts, PayoutBatchService batches) {
    this.payouts = payouts;
    this.batches = batches;
  }

  @GetMapping
  @PreAuthorize(PROPOSE)
  public List<PayoutView> list(@RequestParam(defaultValue = "PROPOSED") String status) {
    return payouts.listByStatus(status);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(PROPOSE)
  public PayoutView propose(
      Authentication authentication, @Valid @RequestBody ProposeRequest request) {
    return payouts.propose(Actor.from(authentication), request.sellerId(), request.amountKrw());
  }

  @PostMapping("/batches")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(PROPOSE)
  public BatchView proposeBatch(Authentication authentication) {
    return batches.propose(Actor.from(authentication));
  }

  @PostMapping("/{id}/approve")
  @PreAuthorize(APPROVE)
  public PayoutView approve(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken) {
    return payouts.approve(Actor.from(authentication), id, stepUpToken);
  }

  @PostMapping("/{id}/reject")
  @PreAuthorize(APPROVE)
  public PayoutView reject(Authentication authentication, @PathVariable("id") UUID id) {
    return payouts.reject(Actor.from(authentication), id);
  }
}
