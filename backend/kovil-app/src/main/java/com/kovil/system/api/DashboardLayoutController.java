package com.kovil.system.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.system.SettingsService;
import com.kovil.system.dashboard.DashboardLayoutService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own dashboard widget order (spec 4.8). Never shared between users. */
@RestController
@RequestMapping("/v1/me/dashboard/layout")
class DashboardLayoutController {

  private final DashboardLayoutService layouts;

  DashboardLayoutController(DashboardLayoutService layouts) {
    this.layouts = layouts;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  Layout get(Authentication authentication) {
    return new Layout(layouts.get(Actor.from(authentication).userId()));
  }

  @PutMapping
  @PreAuthorize("isAuthenticated()")
  Layout put(Authentication authentication, @RequestBody Layout body) {
    if (body == null || body.widgetIds() == null) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, SettingsService.VALIDATION, "widgetIds required");
    }
    try {
      return new Layout(layouts.save(Actor.from(authentication).userId(), body.widgetIds()));
    } catch (IllegalArgumentException e) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, SettingsService.VALIDATION, e.getMessage());
    }
  }

  record Layout(List<String> widgetIds) {}
}
