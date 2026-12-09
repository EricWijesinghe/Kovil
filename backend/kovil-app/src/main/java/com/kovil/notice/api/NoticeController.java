package com.kovil.notice.api;

import com.kovil.notice.api.NoticeDtos.NoticeItem;
import com.kovil.notice.internal.NoticeService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public consumer notices, in the reader's language (English fallback). */
@RestController
@RequestMapping("/v1/notices")
public class NoticeController {

  private final NoticeService service;

  public NoticeController(NoticeService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("permitAll()")
  public List<NoticeItem> consumerFeed(@RequestParam(required = false) String locale) {
    return service.feed(NoticeAudience.CONSUMER, locale);
  }
}
