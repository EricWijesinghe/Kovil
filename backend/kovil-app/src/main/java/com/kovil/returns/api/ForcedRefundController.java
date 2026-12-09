package com.kovil.returns.api;

import com.kovil.returns.api.ForcedRefundDtos.DecisionRequest;
import com.kovil.returns.api.ForcedRefundDtos.ForcedRefundRequest;
import com.kovil.returns.api.ForcedRefundDtos.ForcedRefundView;
import com.kovil.returns.internal.ForcedRefundService;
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

/** Claims mediation: CS requests a discretionary refund, finance approves or rejects it. */
@RestController
@RequestMapping("/v1/admin")
public class ForcedRefundController {

  private final ForcedRefundService service;

  public ForcedRefundController(ForcedRefundService service) {
    this.service = service;
  }

  @PostMapping("/returns/{returnId}/forced-refund")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + ReturnPermissions.CLAIM_MEDIATE + "')")
  public ForcedRefundView request(
      Authentication authentication,
      @PathVariable UUID returnId,
      @Valid @RequestBody ForcedRefundRequest body) {
    return service.request(Actor.from(authentication), returnId, body);
  }

  @GetMapping("/forced-refunds")
  @PreAuthorize("hasAuthority('" + ReturnPermissions.FORCED_REFUND_APPROVE + "')")
  public List<ForcedRefundView> list(
      @RequestParam(name = "status", defaultValue = "PENDING") String status) {
    return service.list(status);
  }

  /** Accepted: the refund settles asynchronously at the PG. Needs a fresh step-up token. */
  @PostMapping("/forced-refunds/{id}/approve")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @PreAuthorize("hasAuthority('" + ReturnPermissions.FORCED_REFUND_APPROVE + "')")
  public void approve(
      Authentication authentication,
      @PathVariable UUID id,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken) {
    service.approve(Actor.from(authentication), id, stepUpToken);
  }

  @PostMapping("/forced-refunds/{id}/reject")
  @PreAuthorize("hasAuthority('" + ReturnPermissions.FORCED_REFUND_APPROVE + "')")
  public ForcedRefundView reject(
      Authentication authentication,
      @PathVariable UUID id,
      @Valid @RequestBody DecisionRequest body) {
    return service.reject(Actor.from(authentication), id, body);
  }
}
