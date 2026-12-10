package com.kovil.system.api;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Permissions;
import com.kovil.shared.security.StepUpVerifier;
import com.kovil.system.SettingHistory;
import com.kovil.system.SettingSave;
import com.kovil.system.SettingSaveResult;
import com.kovil.system.SettingSchedule;
import com.kovil.system.SettingScheduleService;
import com.kovil.system.SettingView;
import com.kovil.system.SettingsService;
import com.kovil.system.UpdateOutcome;
import com.kovil.system.api.AdminSystemDtos.ChangeRequestResponse;
import com.kovil.system.api.AdminSystemDtos.SettingResponse;
import com.kovil.system.api.AdminSystemDtos.SettingUpdate;
import com.kovil.system.registry.ResolvedSetting;
import com.kovil.system.registry.SettingSpec;
import com.kovil.system.registry.SettingSpec.Applies;
import com.kovil.system.registry.SettingSpec.DangerDirection;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** Control center settings API. Critical writes are queued as change requests (ADR-019). */
@RestController
@RequestMapping("/v1/admin/settings")
class SettingsController {

  private static final String READ = "hasAuthority('" + Permissions.SETTING_READ + "')";
  private static final String WRITE = "hasAuthority('" + Permissions.SETTING_WRITE + "')";
  private static final int DEFAULT_HISTORY = 50;

  /**
   * Keys that also need a fee authority on every generic write path (the fee endpoint checks it
   * too).
   */
  private static final Map<String, String> FEE_MANAGED =
      Map.of("fees.pg.tossContractRateBp", "settlement:fee:manage");

  private final SettingsService service;
  private final SettingScheduleService schedules;

  SettingsController(SettingsService service, SettingScheduleService schedules) {
    this.service = service;
    this.schedules = schedules;
  }

  @GetMapping
  @PreAuthorize(READ)
  List<SettingResponse> list() {
    return service.list().stream().map(SettingResponse::of).toList();
  }

  @GetMapping("/registry")
  @PreAuthorize(READ)
  List<RegistryEntry> registry(Authentication authentication) {
    return service.views(Actor.from(authentication)).stream().map(RegistryEntry::of).toList();
  }

  @GetMapping("/{key}/history")
  @PreAuthorize(READ)
  List<HistoryResponse> history(
      @PathVariable String key, @RequestParam(required = false) Integer limit) {
    int size = limit == null ? DEFAULT_HISTORY : limit;
    return service.history(key, size).stream().map(HistoryResponse::of).toList();
  }

  @PutMapping("/{key}")
  @PreAuthorize(WRITE)
  ResponseEntity<Object> update(
      Authentication authentication,
      @PathVariable String key,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @RequestBody SettingUpdate body) {
    requireFeeAuthority(authentication, key);
    if (body.value() == null) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, SettingsService.VALIDATION, "value required (null resets)");
    }
    UpdateOutcome outcome =
        service.update(Actor.from(authentication), key, body.value(), stepUpToken);
    return switch (outcome) {
      case UpdateOutcome.Applied a -> ResponseEntity.ok(SettingResponse.of(a.setting()));
      case UpdateOutcome.Requested r ->
          ResponseEntity.status(HttpStatus.ACCEPTED).body(ChangeRequestResponse.of(r.request()));
    };
  }

  /** Group save, all-or-nothing. {@code dryRun: true} returns the diff and writes nothing. */
  @PutMapping("/groups/{group}")
  @PreAuthorize(WRITE)
  ResponseEntity<SaveResponse> saveGroup(
      Authentication authentication,
      @PathVariable String group,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @RequestBody SettingSave body) {
    if (body.changes() != null) {
      body.changes().keySet().forEach(key -> requireFeeAuthority(authentication, key));
    }
    SettingSaveResult result = service.save(Actor.from(authentication), group, body, stepUpToken);
    return SaveResponse.respond(result);
  }

  /** Writes a new version carrying the value of an older one. History is kept. */
  @PostMapping("/{key}/rollback")
  @PreAuthorize(WRITE)
  ResponseEntity<SaveResponse> rollback(
      Authentication authentication,
      @PathVariable String key,
      @RequestParam int to,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken) {
    requireFeeAuthority(authentication, key);
    SettingSaveResult result = service.rollback(Actor.from(authentication), key, to, stepUpToken);
    return SaveResponse.respond(result);
  }

  @PostMapping("/schedule")
  @PreAuthorize(WRITE)
  ResponseEntity<ScheduleResponse> schedule(
      Authentication authentication, @RequestBody ScheduleCreate body) {
    if (body.key() == null || body.value() == null || body.applyAt() == null) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, SettingsService.VALIDATION, "key, value, applyAt required");
    }
    requireFeeAuthority(authentication, body.key());
    SettingSchedule row =
        schedules.create(Actor.from(authentication), body.key(), body.value(), body.applyAt());
    return ResponseEntity.status(HttpStatus.CREATED).body(ScheduleResponse.of(row));
  }

  @GetMapping("/schedule")
  @PreAuthorize(READ)
  List<ScheduleResponse> listSchedules() {
    return schedules.list().stream().map(ScheduleResponse::of).toList();
  }

  @DeleteMapping("/schedule/{id}")
  @PreAuthorize(WRITE)
  ScheduleResponse cancel(Authentication authentication, @PathVariable UUID id) {
    return ScheduleResponse.of(schedules.cancel(Actor.from(authentication), id));
  }

  /**
   * Fee-managed keys are refused with no write and no audit row unless the caller holds the fee
   * authority.
   */
  private static void requireFeeAuthority(Authentication authentication, String key) {
    String needed = FEE_MANAGED.get(key);
    if (needed == null) {
      return;
    }
    boolean held =
        authentication.getAuthorities().stream().anyMatch(a -> needed.equals(a.getAuthority()));
    if (!held) {
      throw ProblemException.forbidden(key + ": requires " + needed);
    }
  }

  record SaveResponse(boolean dryRun, List<ChangeResponse> changes) {
    /** 202 when any change was queued as a change request, else 200. */
    static ResponseEntity<SaveResponse> respond(SettingSaveResult r) {
      boolean queued =
          r.changes().stream().anyMatch(e -> e.outcome() == SettingSaveResult.Outcome.REQUESTED);
      HttpStatus status = queued ? HttpStatus.ACCEPTED : HttpStatus.OK;
      return ResponseEntity.status(status)
          .body(
              new SaveResponse(r.dryRun(), r.changes().stream().map(ChangeResponse::of).toList()));
    }
  }

  record ChangeResponse(
      String key,
      JsonNode oldValue,
      JsonNode newValue,
      DangerDirection dangerDirection,
      Applies applies,
      boolean critical,
      boolean dangerous,
      String outcome,
      Integer version,
      UUID changeRequestId) {
    static ChangeResponse of(SettingSaveResult.Entry e) {
      UUID crId = e.changeRequest() == null ? null : e.changeRequest().id();
      return new ChangeResponse(
          e.key(),
          e.oldValue(),
          e.newValue(),
          e.dangerDirection(),
          e.applies(),
          e.critical(),
          e.dangerous(),
          e.outcome().name(),
          e.version(),
          crId);
    }
  }

  record RegistryEntry(
      SettingSpec spec,
      JsonNode value,
      ResolvedSetting.Source source,
      int version,
      boolean editable) {
    static RegistryEntry of(SettingView v) {
      return new RegistryEntry(
          v.spec(), v.resolved().value(), v.resolved().source(), v.version(), v.editable());
    }
  }

  record HistoryResponse(
      int version,
      JsonNode oldValue,
      JsonNode newValue,
      Long actorId,
      String actorRole,
      String reason,
      UUID changeRequestId,
      Instant createdAt) {
    static HistoryResponse of(SettingHistory h) {
      return new HistoryResponse(
          h.version(),
          h.oldValue(),
          h.newValue(),
          h.actorId(),
          h.actorRole(),
          h.reason(),
          h.changeRequestId(),
          h.createdAt());
    }
  }

  record ScheduleCreate(String key, JsonNode value, Instant applyAt) {}

  record ScheduleResponse(
      UUID id,
      String key,
      JsonNode value,
      Instant applyAt,
      String status,
      Instant appliedAt,
      UUID changeRequestId,
      String failureReason) {
    static ScheduleResponse of(SettingSchedule s) {
      return new ScheduleResponse(
          s.id(),
          s.key(),
          s.value(),
          s.applyAt(),
          s.status(),
          s.appliedAt(),
          s.changeRequestId(),
          s.failureReason());
    }
  }
}
