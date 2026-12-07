package com.kovil.system.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Permissions;
import com.kovil.system.live.ConfigStreamHub;
import com.kovil.system.live.LiveAudience;
import com.kovil.system.live.LiveEvent;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Helpers for PublicConfigController; kept out of the @RestController so every handler stays
 * annotated.
 */
final class PublicConfigSupport {

  private PublicConfigSupport() {}

  static void requireAuthIfNeeded(LiveAudience audience, Authentication authentication) {
    if (!audience.requiresAuth()) {
      return;
    }
    boolean canRead =
        authentication != null
            && authentication.getAuthorities().stream()
                .anyMatch(authority -> Permissions.SETTING_READ.equals(authority.getAuthority()));
    if (!canRead) {
      throw ProblemException.forbidden("setting:read required for this audience");
    }
  }

  static long parseLastEventId(String raw) {
    if (raw == null || raw.isBlank()) {
      return ConfigStreamHub.NO_REPLAY;
    }
    try {
      return Long.parseLong(raw.trim());
    } catch (NumberFormatException malformed) {
      return ConfigStreamHub.NO_REPLAY;
    }
  }

  static void send(SseEmitter emitter, LiveEvent event) {
    try {
      emitter.send(
          SseEmitter.event().id(String.valueOf(event.version())).name("config").data(event));
    } catch (IOException broken) {
      emitter.completeWithError(broken);
    }
  }
}
