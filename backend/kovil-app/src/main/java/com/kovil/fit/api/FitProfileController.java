package com.kovil.fit.api;

import com.kovil.fit.api.FitDtos.FitProfileRequest;
import com.kovil.fit.api.FitDtos.FitProfileView;
import com.kovil.fit.internal.FitProfileService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own fit profile. Every operation is scoped to the caller. */
@RestController
@RequestMapping("/v1/me/fit-profile")
public class FitProfileController {

  private static final String MANAGE_AUTHORITY = "hasAuthority('" + FitPermissions.MANAGE + "')";

  private final FitProfileService service;

  public FitProfileController(FitProfileService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(MANAGE_AUTHORITY)
  public FitProfileView get(Authentication authentication) {
    return service.get(Actor.from(authentication).userId());
  }

  @PutMapping
  @PreAuthorize(MANAGE_AUTHORITY)
  public FitProfileView save(
      Authentication authentication, @Valid @RequestBody FitProfileRequest request) {
    return service.save(Actor.from(authentication).userId(), request);
  }

  /** Removes body metrics, body shape and usual sizes. */
  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MANAGE_AUTHORITY)
  public void delete(Authentication authentication) {
    service.delete(Actor.from(authentication).userId());
  }
}
