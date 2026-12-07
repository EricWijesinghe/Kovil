package com.kovil.catalog.api;

import com.kovil.catalog.api.NewcomerDtos.AttributeSet;
import com.kovil.catalog.internal.NewcomerAttributeService;
import com.kovil.shared.security.Actor;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Seller writes the category attributes (food labelling fields) of their own product. */
@RestController
@RequestMapping("/v1/seller/products")
public class NewcomerSellerController {

  private static final String WRITE = "hasAuthority('" + CatalogPermissions.PRODUCT_WRITE + "')";

  private final NewcomerAttributeService attributes;

  public NewcomerSellerController(NewcomerAttributeService attributes) {
    this.attributes = attributes;
  }

  @PutMapping("/{id}/attributes")
  @PreAuthorize(WRITE)
  public AttributeSet save(
      Authentication authentication, @PathVariable UUID id, @RequestBody Map<String, Object> body) {
    return attributes.save(Actor.from(authentication).userId(), id, body);
  }
}
