package com.kovil.system.api;

import com.kovil.rbac.CapabilityMatrix;
import com.kovil.shared.security.Actor;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The caller's per-key capability cells. The console hides rows from this, never from role checks.
 */
@RestController
@RequestMapping("/v1/me/capabilities")
public class CapabilityController {

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public Map<String, Map<String, Boolean>> mine(Authentication authentication) {
    Actor actor = Actor.from(authentication);
    Map<String, Map<String, Boolean>> out = new LinkedHashMap<>();
    CapabilityMatrix.forRoles(actor.roles()).forEach((key, cell) -> out.put(key, cell.toMap()));
    return out;
  }
}
