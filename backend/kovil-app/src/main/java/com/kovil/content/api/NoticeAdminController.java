package com.kovil.content.api;

import com.kovil.content.NoticeService;
import com.kovil.content.api.ContentDtos.IdResponse;
import com.kovil.content.api.NoticeDtos.NoticeRequest;
import com.kovil.content.api.NoticeDtos.NoticeView;
import com.kovil.content.api.NoticeDtos.TranslationPreview;
import com.kovil.content.api.NoticeDtos.TranslationRequest;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff notices for consumers and sellers. Publishing and reading both need content:publish. */
@RestController
@RequestMapping("/v1/admin/notices")
public class NoticeAdminController {

  private static final String PUBLISH = "hasAuthority('content:publish')";

  private final NoticeService notices;

  public NoticeAdminController(NoticeService notices) {
    this.notices = notices;
  }

  @GetMapping
  @PreAuthorize(PUBLISH)
  public List<NoticeView> list(
      @RequestParam String audience, @RequestParam(required = false) Integer limit) {
    return notices.list(audience, limit);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(PUBLISH)
  public IdResponse publish(Authentication authentication, @Valid @RequestBody NoticeRequest body) {
    return new IdResponse(notices.publish(Actor.from(authentication), body));
  }

  @PostMapping("/translation-preview")
  @PreAuthorize(PUBLISH)
  public TranslationPreview preview(
      Authentication authentication, @Valid @RequestBody TranslationRequest body) {
    return notices.preview(Actor.from(authentication), body.text(), body.locale());
  }
}
