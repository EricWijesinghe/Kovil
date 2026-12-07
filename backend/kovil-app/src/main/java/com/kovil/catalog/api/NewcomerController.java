package com.kovil.catalog.api;

import com.kovil.catalog.api.NewcomerDtos.AttributeSchema;
import com.kovil.catalog.api.NewcomerDtos.NeedDetail;
import com.kovil.catalog.api.NewcomerDtos.NeedList;
import com.kovil.catalog.internal.NewcomerAttributeService;
import com.kovil.catalog.internal.NewcomerService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Public newcomer hub (by need) and category attribute schemas. */
@RestController
public class NewcomerController {

  private final NewcomerService newcomer;
  private final NewcomerAttributeService attributes;

  public NewcomerController(NewcomerService newcomer, NewcomerAttributeService attributes) {
    this.newcomer = newcomer;
    this.attributes = attributes;
  }

  @GetMapping("/v1/newcomer/needs")
  @PreAuthorize("permitAll()")
  public NeedList needs(@RequestParam(required = false) String lang) {
    return newcomer.needs(lang);
  }

  @GetMapping("/v1/newcomer/needs/{slug}")
  @PreAuthorize("permitAll()")
  public NeedDetail need(@PathVariable String slug, @RequestParam(required = false) String lang) {
    return newcomer.need(slug, lang);
  }

  @GetMapping("/v1/categories/{slug}/attribute-schema")
  @PreAuthorize("permitAll()")
  public AttributeSchema schema(@PathVariable String slug) {
    return attributes.schema(slug);
  }
}
