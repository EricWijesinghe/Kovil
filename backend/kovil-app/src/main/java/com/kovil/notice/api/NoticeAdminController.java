package com.kovil.notice.api;

import com.kovil.notice.api.NoticeDtos.NoticeRequest;
import com.kovil.notice.api.NoticeDtos.NoticeView;
import com.kovil.notice.internal.NoticeService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff notice console. Reads need notice:admin:read; publishing needs notice:admin:write. */
@RestController
@RequestMapping("/v1/admin/notices")
public class NoticeAdminController {

  private static final String READ = "hasAuthority('" + NoticePermissions.READ + "')";
  private static final String WRITE = "hasAuthority('" + NoticePermissions.WRITE + "')";

  private final NoticeService notices;

  public NoticeAdminController(NoticeService notices) {
    this.notices = notices;
  }

  @GetMapping
  @PreAuthorize(READ)
  public List<NoticeView> recent() {
    return notices.recent();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(WRITE)
  public NoticeView publish(Authentication authentication, @Valid @RequestBody NoticeRequest body) {
    return notices.publish(Actor.from(authentication), body);
  }
}
