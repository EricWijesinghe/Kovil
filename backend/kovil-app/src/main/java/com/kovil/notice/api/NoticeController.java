package com.kovil.notice.api;

import com.kovil.notice.api.NoticeDtos.NoticeView;
import com.kovil.notice.internal.NoticeService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Published notices for the apps. Open to guests; publishing is in AdminNoticeController. */
@RestController
public class NoticeController {

  private final NoticeService service;

  public NoticeController(NoticeService service) {
    this.service = service;
  }

  @GetMapping("/v1/notices")
  @PreAuthorize("permitAll()")
  public List<NoticeView> published(
      @RequestParam(defaultValue = NoticeDtos.CONSUMER) String audience) {
    return service.list(NoticeDtos.checkedAudience(audience));
  }
}
