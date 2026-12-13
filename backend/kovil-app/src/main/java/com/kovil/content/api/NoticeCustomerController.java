package com.kovil.content.api;

import com.kovil.content.NoticeService;
import com.kovil.content.api.NoticeDtos.CustomerNotice;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Customer app notices: published CONSUMER notices, read-only. */
@RestController
@RequestMapping("/v1/notices")
public class NoticeCustomerController {

  private final NoticeService notices;

  public NoticeCustomerController(NoticeService notices) {
    this.notices = notices;
  }

  @GetMapping
  @PreAuthorize("isAuthenticated()")
  public List<CustomerNotice> list(@RequestParam(required = false) Integer limit) {
    return notices.consumerNotices(limit);
  }

  @GetMapping("/{id}")
  @PreAuthorize("isAuthenticated()")
  public CustomerNotice get(@PathVariable UUID id) {
    return notices.consumerNotice(id);
  }
}
