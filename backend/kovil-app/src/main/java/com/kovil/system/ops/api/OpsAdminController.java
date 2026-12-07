package com.kovil.system.ops.api;

import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.ops.FeatureCheckService;
import com.kovil.system.ops.OpsAdminService;
import com.kovil.system.ops.api.OpsDtos.CheckResponse;
import com.kovil.system.ops.api.OpsDtos.ConfirmResponse;
import com.kovil.system.ops.api.OpsDtos.PreviewRequest;
import com.kovil.system.ops.api.OpsDtos.WriteRequest;
import com.kovil.system.ops.api.OpsDtos.WriteResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** DEVELOPER-only ops console: confirm previews, routed writes, feature self-tests. */
@RestController
@RequestMapping("/v1/admin/ops")
class OpsAdminController {

  private final OpsAdminService ops;
  private final FeatureCheckService checks;

  OpsAdminController(OpsAdminService ops, FeatureCheckService checks) {
    this.ops = ops;
    this.checks = checks;
  }

  @PostMapping("/preview")
  @PreAuthorize("hasAuthority('" + Permissions.FLAG_READ + "')")
  ConfirmResponse preview(@RequestBody PreviewRequest body) {
    return ConfirmResponse.of(ops.preview(body.key(), body.value()));
  }

  @PostMapping("/settings/{key}")
  @PreAuthorize("hasAuthority('" + Permissions.FLAG_WRITE + "')")
  WriteResponse write(
      Authentication authentication,
      @PathVariable String key,
      @RequestBody WriteRequest body,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken) {
    return WriteResponse.of(
        ops.write(Actor.from(authentication), key, body.value(), body.confirm(), stepUpToken));
  }

  @PostMapping("/feature-checks/{key}")
  @PreAuthorize("hasAuthority('" + Permissions.FLAG_WRITE + "')")
  CheckResponse runFeatureCheck(Authentication authentication, @PathVariable String key) {
    return CheckResponse.of(checks.run(Actor.from(authentication), key));
  }
}
