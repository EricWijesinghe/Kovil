package com.kovil.notice.api;

import com.kovil.notice.api.NoticeDtos.NoticeItem;
import com.kovil.notice.internal.NoticeService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller notices (fee changes, policy changes). Korean original. */
@RestController
@RequestMapping("/v1/seller/notices")
public class SellerNoticeController {

  private final NoticeService service;

  public SellerNoticeController(NoticeService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize("hasRole('SELLER')")
  public List<NoticeItem> sellerFeed() {
    return service.feed(NoticeAudience.SELLER, "ko");
  }
}
