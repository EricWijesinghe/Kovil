package com.kovil.media.api;

import com.kovil.media.api.MediaDtos.MediaAssetView;
import com.kovil.media.api.MediaDtos.UploadRequest;
import com.kovil.media.api.MediaDtos.UploadTicket;
import com.kovil.media.internal.MediaService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Caller-scoped upload flow: ticket, complete, status. Every lookup is limited to the owner. */
@RestController
@RequestMapping("/v1/media")
public class MediaController {

  private final MediaService service;

  public MediaController(MediaService service) {
    this.service = service;
  }

  @PostMapping("/uploads")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + MediaPermissions.UPLOAD + "')")
  public UploadTicket createUpload(
      Authentication authentication, @Valid @RequestBody UploadRequest request) {
    return service.createUpload(Actor.from(authentication), request);
  }

  @PostMapping("/uploads/{id}/complete")
  @ResponseStatus(HttpStatus.ACCEPTED)
  @PreAuthorize("hasAuthority('" + MediaPermissions.UPLOAD + "')")
  public MediaAssetView complete(Authentication authentication, @PathVariable("id") UUID id) {
    return service.complete(Actor.from(authentication).userId(), id);
  }

  @GetMapping("/{id}")
  @PreAuthorize("hasAuthority('" + MediaPermissions.READ + "')")
  public MediaAssetView get(Authentication authentication, @PathVariable("id") UUID id) {
    return service.get(Actor.from(authentication).userId(), id);
  }
}
