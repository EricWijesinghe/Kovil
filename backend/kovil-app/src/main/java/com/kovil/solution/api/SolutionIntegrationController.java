package com.kovil.solution.api;

import com.kovil.shared.security.Actor;
import com.kovil.solution.api.SolutionDtos.IntegrationView;
import com.kovil.solution.api.SolutionDtos.IssueKeyRequest;
import com.kovil.solution.api.SolutionDtos.IssuedApiKey;
import com.kovil.solution.api.SolutionDtos.SyncErrorView;
import com.kovil.solution.internal.SolutionIntegrationService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Seller center > Integration. Authorization is checked in the service through rbac. */
@RestController
@RequestMapping("/v1/seller/integration")
public class SolutionIntegrationController {

  private static final String AUTHENTICATED = "isAuthenticated()";

  private final SolutionIntegrationService service;

  public SolutionIntegrationController(SolutionIntegrationService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(AUTHENTICATED)
  public IntegrationView status(Authentication authentication) {
    return service.status(Actor.from(authentication).userId());
  }

  /** Issue or rotate the API key. The key in the response is shown once. */
  @PostMapping("/api-key")
  @PreAuthorize(AUTHENTICATED)
  public IssuedApiKey issueApiKey(
      @RequestBody IssueKeyRequest request, Authentication authentication) {
    return service.issueApiKey(Actor.from(authentication).userId(), request.solutionName());
  }

  @PostMapping("/disconnect")
  @PreAuthorize(AUTHENTICATED)
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void disconnect(Authentication authentication) {
    service.disconnect(Actor.from(authentication).userId());
  }

  @GetMapping("/errors")
  @PreAuthorize(AUTHENTICATED)
  public List<SyncErrorView> errors(Authentication authentication) {
    return service.errors(Actor.from(authentication).userId());
  }
}
