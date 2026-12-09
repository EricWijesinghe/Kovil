package com.kovil.notice.api;

import com.kovil.notice.api.NoticeDtos.CreatedId;
import com.kovil.notice.api.NoticeDtos.NewNotice;
import com.kovil.notice.api.NoticeDtos.NoticeView;
import com.kovil.notice.api.NoticeDtos.TranslateRequest;
import com.kovil.notice.api.NoticeDtos.Translated;
import com.kovil.notice.internal.NoticeService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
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

/** Staff publishing of consumer and seller notices. */
@RestController
@RequestMapping("/v1/admin/notices")
public class AdminNoticeController {

  private final NoticeService service;

  public AdminNoticeController(NoticeService service) {
    this.service = service;
  }

  @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
  @GetMapping
  public List<NoticeView> list(@RequestParam(required = false) String audience) {
    return service.list(audience == null ? null : NoticeDtos.checkedAudience(audience));
  }

  @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
  @PostMapping
  public ResponseEntity<CreatedId> publish(
      Authentication authentication, @Valid @RequestBody NewNotice request) {
    NoticeDtos.checkedAudience(request.audience());
    UUID id = service.publish(Actor.from(authentication).userId(), request);
    return ResponseEntity.status(HttpStatus.CREATED).body(new CreatedId(id));
  }

  @PreAuthorize("hasAnyRole('ADMIN','DEVELOPER')")
  @PostMapping("/translate-preview")
  public Translated translate(@Valid @RequestBody TranslateRequest request) {
    return new Translated(service.translatePreview(request.text(), request.locale()));
  }
}
