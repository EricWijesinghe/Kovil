package com.kovil.returns.api;

import com.kovil.returns.api.ReturnDtos.DiscretionaryDecision;
import com.kovil.returns.api.ReturnDtos.DiscretionaryRefundRequest;
import com.kovil.returns.api.ReturnDtos.DiscretionaryRefundView;
import com.kovil.returns.internal.DiscretionaryRefundService;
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

/**
 * A-16: CS requests a discretionary refund on a claim; finance approves (fresh step-up required,
 * money moves) or rejects it.
 */
@RestController
@RequestMapping("/v1/admin")
public class AdminDiscretionaryRefundController {

  private static final String MEDIATE = "hasAuthority('" + ReturnPermissions.MEDIATE + "')";
  private static final String APPROVE =
      "hasAuthority('" + ReturnPermissions.DISCRETIONARY_APPROVE + "')";

  private final DiscretionaryRefundService service;

  public AdminDiscretionaryRefundController(DiscretionaryRefundService service) {
    this.service = service;
  }

  @PostMapping("/returns/{id}/discretionary-refunds")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(MEDIATE)
  public DiscretionaryRefundView request(
      Authentication authentication,
      @PathVariable("id") UUID returnId,
      @Valid @RequestBody DiscretionaryRefundRequest body) {
    return service.request(
        Actor.from(authentication).userId(), returnId, body.amountKrw(), body.reason().trim());
  }

  @GetMapping("/discretionary-refunds")
  @PreAuthorize(APPROVE)
  public List<DiscretionaryRefundView> list(
      @RequestParam(name = "status", required = false) String status,
      @RequestParam(name = "limit", required = false) Integer limit) {
    return service.list(status, limit);
  }

  @PostMapping("/discretionary-refunds/{id}/approve")
  @PreAuthorize(APPROVE)
  public DiscretionaryRefundView approve(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @Valid @RequestBody(required = false) DiscretionaryDecision body) {
    return service.approve(
        Actor.from(authentication), id, body == null ? null : body.cleanNote(), stepUpToken);
  }

  @PostMapping("/discretionary-refunds/{id}/reject")
  @PreAuthorize(APPROVE)
  public DiscretionaryRefundView reject(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody(required = false) DiscretionaryDecision body) {
    return service.reject(
        Actor.from(authentication).userId(), id, body == null ? null : body.cleanNote());
  }
}
