package com.kovil.content.api;

import com.kovil.content.ContentService;
import com.kovil.content.api.ContentDtos.PageRequest;
import com.kovil.content.api.ContentDtos.PageView;
import com.kovil.shared.security.Actor;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff CRUD for CMS pages. Editing needs content:write; changing status needs content:publish. */
@RestController
@RequestMapping("/v1/admin/content/pages")
class ContentAdminController {

  private static final String WRITE = "hasAuthority('content:write')";
  private static final String PUBLISH = "hasAuthority('content:publish')";

  private final ContentService service;

  ContentAdminController(ContentService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(WRITE)
  List<PageView> list(
      @RequestParam(defaultValue = "DRAFT") String status,
      @RequestParam(required = false) Integer limit) {
    return service.listByStatus(status, limit);
  }

  @GetMapping("/{id}")
  @PreAuthorize(WRITE)
  PageView get(@PathVariable UUID id) {
    return service.admin(id);
  }

  @PostMapping
  @PreAuthorize(WRITE)
  ResponseEntity<ContentDtos.IdResponse> create(
      Authentication authentication, @RequestBody PageRequest body) {
    UUID id = service.create(body, Actor.from(authentication).userId());
    return ResponseEntity.status(HttpStatus.CREATED).body(new ContentDtos.IdResponse(id));
  }

  @PutMapping("/{id}")
  @PreAuthorize(WRITE)
  ResponseEntity<Void> update(@PathVariable UUID id, @RequestBody PageRequest body) {
    service.update(id, body);
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/{id}/status")
  @PreAuthorize(PUBLISH)
  ResponseEntity<Void> status(@PathVariable UUID id, @RequestBody ContentDtos.StatusRequest body) {
    service.setStatus(id, body.status());
    return ResponseEntity.noContent().build();
  }
}
