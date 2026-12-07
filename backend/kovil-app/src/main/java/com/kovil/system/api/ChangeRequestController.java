package com.kovil.system.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.shared.web.RequestParams;
import com.kovil.system.ChangeRequest;
import com.kovil.system.ChangeRequestService;
import com.kovil.system.api.AdminSystemDtos.ChangeRequestCreate;
import com.kovil.system.api.AdminSystemDtos.ChangeRequestPage;
import com.kovil.system.api.AdminSystemDtos.ChangeRequestResponse;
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

@RestController
@RequestMapping("/v1/admin/change-requests")
class ChangeRequestController {

  private static final String CRITICAL =
      "hasAuthority('" + Permissions.SETTING_CRITICAL_WRITE + "')";
  private static final int DEFAULT_LIMIT = 50;

  private final ChangeRequestService changes;

  ChangeRequestController(ChangeRequestService changes) {
    this.changes = changes;
  }

  @GetMapping
  @PreAuthorize(CRITICAL)
  ChangeRequestPage list(
      @RequestParam(required = false) String cursor,
      @RequestParam(required = false) Integer limit) {
    int size = limit == null ? DEFAULT_LIMIT : limit;
    List<ChangeRequest> rows = changes.page(RequestParams.uuidCursor(cursor), size);
    String next = rows.size() < size ? null : rows.getLast().id().toString();
    return new ChangeRequestPage(rows.stream().map(ChangeRequestResponse::of).toList(), next);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(CRITICAL)
  ChangeRequestResponse create(
      Authentication authentication,
      @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @RequestBody ChangeRequestCreate body) {
    if (body.settingKey() == null || body.value() == null) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "settingKey and value required");
    }
    ChangeRequest cr =
        changes.request(
            Actor.from(authentication),
            body.settingKey(),
            body.value(),
            idempotencyKey,
            stepUpToken);
    return ChangeRequestResponse.of(cr);
  }

  @PostMapping("/{id}/apply")
  @PreAuthorize(CRITICAL)
  ChangeRequestResponse apply(
      Authentication authentication,
      @PathVariable UUID id,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken) {
    return ChangeRequestResponse.of(changes.apply(Actor.from(authentication), id, stepUpToken));
  }
}
