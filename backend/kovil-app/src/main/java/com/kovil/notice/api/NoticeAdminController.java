package com.kovil.notice.api;

import com.kovil.notice.api.NoticeDtos.CreatedId;
import com.kovil.notice.api.NoticeDtos.NewNotice;
import com.kovil.notice.api.NoticeDtos.NoticeView;
import com.kovil.notice.api.NoticeDtos.TranslationPreview;
import com.kovil.notice.api.NoticeDtos.TranslationRequest;
import com.kovil.notice.internal.NoticeService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin notice writing (A-23). Publishing and the translation preview are General Manager actions.
 */
@RestController
@RequestMapping("/v1/admin/notices")
public class NoticeAdminController {

  private static final String ADMIN_ROLES = "hasAnyRole('ADMIN','DEVELOPER')";

  private final NoticeService service;

  public NoticeAdminController(NoticeService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(ADMIN_ROLES)
  public List<NoticeView> list(@RequestParam(required = false) NoticeAudience audience) {
    return service.list(audience);
  }

  @PostMapping
  @PreAuthorize(ADMIN_ROLES)
  public ResponseEntity<CreatedId> publish(
      Authentication authentication, @Valid @RequestBody NewNotice body) {
    CreatedId created = new CreatedId(service.publish(Actor.from(authentication), body));
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  @PostMapping("/translation-preview")
  @PreAuthorize(ADMIN_ROLES)
  public TranslationPreview preview(@Valid @RequestBody TranslationRequest body) {
    return service.preview(body);
  }
}
