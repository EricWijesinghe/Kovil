package com.kovil.content.api;

import com.kovil.content.ContentService;
import com.kovil.content.api.ContentDtos.PageView;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public read of live CMS pages. Drafts, archived pages and future publish dates never appear. */
@RestController
@RequestMapping("/v1/content")
class ContentPublicController {

  private final ContentService service;

  ContentPublicController(ContentService service) {
    this.service = service;
  }

  @PreAuthorize("permitAll()")
  @GetMapping("/{kind}")
  List<PageView> list(@PathVariable String kind, @RequestParam(required = false) Integer limit) {
    return service.listLive(kind, limit);
  }

  @PreAuthorize("permitAll()")
  @GetMapping("/{kind}/{slug}")
  PageView one(@PathVariable String kind, @PathVariable String slug) {
    return service.live(kind, slug);
  }
}
