package com.kovil.system.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.SettingsService;
import com.kovil.system.UpdateOutcome;
import com.kovil.system.api.AdminSystemDtos.ChangeRequestResponse;
import com.kovil.system.api.AdminSystemDtos.SettingResponse;
import com.kovil.system.api.AdminSystemDtos.SettingUpdate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/settings")
class SettingsController {

  private static final String KEY_PATTERN = "^[a-z][a-z0-9_.]{0,63}$";

  private final SettingsService service;

  SettingsController(SettingsService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasAuthority('" + Permissions.SETTING_READ + "')")
  List<SettingResponse> list() {
    return service.list().stream().map(SettingResponse::of).toList();
  }

  @PutMapping("/{key}")
  @PreAuthorize("hasAuthority('" + Permissions.SETTING_WRITE + "')")
  ResponseEntity<Object> update(
      Authentication authentication,
      @PathVariable String key,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @RequestBody SettingUpdate body) {
    if (!key.matches(KEY_PATTERN) || body.value() == null) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "invalid key or value");
    }
    UpdateOutcome outcome =
        service.update(Actor.from(authentication), key, body.value(), null, stepUpToken);
    return switch (outcome) {
      case UpdateOutcome.Applied a -> ResponseEntity.ok(SettingResponse.of(a.setting()));
      case UpdateOutcome.Requested r ->
          ResponseEntity.status(HttpStatus.ACCEPTED).body(ChangeRequestResponse.of(r.request()));
    };
  }
}
