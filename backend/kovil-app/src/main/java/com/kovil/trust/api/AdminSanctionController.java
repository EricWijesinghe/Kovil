package com.kovil.trust.api;

import com.kovil.shared.security.Actor;
import com.kovil.trust.api.TrustDtos.AppealDecisionRequest;
import com.kovil.trust.api.TrustDtos.AppealView;
import com.kovil.trust.api.TrustDtos.SanctionRequest;
import com.kovil.trust.api.TrustDtos.SanctionView;
import com.kovil.trust.internal.TrustSanctionService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff sanctions and appeal decisions. All require trust:sanction:write. */
@RestController
@RequestMapping("/v1/admin/trust")
public class AdminSanctionController {

  private static final String WRITE = "hasAuthority('" + TrustPermissions.SANCTION_WRITE + "')";
  private static final String READ = "hasAuthority('" + TrustPermissions.REVIEW_READ + "')";

  private final TrustSanctionService sanctions;

  public AdminSanctionController(TrustSanctionService sanctions) {
    this.sanctions = sanctions;
  }

  /** Sanction history for one account, addressed by its public id (seller detail). */
  @GetMapping("/sanctions")
  @PreAuthorize(READ)
  public List<SanctionView> history(@RequestParam UUID userId) {
    return sanctions.history(userId);
  }

  @PostMapping("/sanctions")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(WRITE)
  public SanctionView issue(
      Authentication authentication, @Valid @RequestBody SanctionRequest body) {
    return sanctions.issueDirect(Actor.from(authentication), body);
  }

  @PostMapping("/sanctions/{id}/lift")
  @PreAuthorize(WRITE)
  public SanctionView lift(Authentication authentication, @PathVariable("id") UUID id) {
    return sanctions.lift(Actor.from(authentication), id);
  }

  @PostMapping("/appeals/{id}/decision")
  @PreAuthorize(WRITE)
  public AppealView decideAppeal(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody AppealDecisionRequest body) {
    return sanctions.decideAppeal(Actor.from(authentication), id, body.decision());
  }
}
