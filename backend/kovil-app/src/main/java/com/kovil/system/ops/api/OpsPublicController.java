package com.kovil.system.ops.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.system.ops.OpsKeys;
import com.kovil.system.ops.OpsSettings;
import com.kovil.system.ops.OpsSettingsReader;
import com.kovil.system.ops.VersionGate;
import com.kovil.system.ops.api.OpsDtos.PublicOpsView;
import com.kovil.system.ops.api.OpsDtos.VersionResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Anonymous reads of the banner, kill-switch list and version floors. Clients poll these. */
@RestController
@RequestMapping("/v1/config")
class OpsPublicController {

  private final OpsSettingsReader reader;

  OpsPublicController(OpsSettingsReader reader) {
    this.reader = reader;
  }

  @GetMapping("/ops")
  @PreAuthorize("permitAll()")
  PublicOpsView ops() {
    return PublicOpsView.of(reader.current());
  }

  @GetMapping("/app-version")
  @PreAuthorize("permitAll()")
  VersionResponse appVersion(
      @RequestParam String platform, @RequestParam(required = false) String version) {
    if (!OpsKeys.PLATFORMS.contains(platform)) {
      throw new ProblemException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "unknown platform");
    }
    OpsSettings s = reader.current();
    String floor = s.minVersions().get(platform);
    VersionGate.Verdict verdict =
        VersionGate.verdict(version == null ? "" : version, floor, s.hardUpdate());
    return new VersionResponse(platform, verdict.name(), floor, s.hardUpdate() ? "hard" : "soft");
  }
}
