package com.kovil.recs.api;

import com.kovil.recs.api.RecsDtos.RelatedList;
import com.kovil.recs.internal.RecsService;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public related-products read (openapi security: []). */
@RestController
@RequestMapping("/v1/products/{id}")
class RecsController {

  private final RecsService service;

  RecsController(RecsService service) {
    this.service = service;
  }

  @GetMapping("/related")
  @PreAuthorize("permitAll()")
  RelatedList related(@PathVariable UUID id, @RequestParam(required = false) String lang) {
    return service.related(id, lang);
  }
}
