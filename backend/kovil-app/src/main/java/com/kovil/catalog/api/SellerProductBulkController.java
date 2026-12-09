package com.kovil.catalog.api;

import com.kovil.catalog.api.CatalogDtos.BulkUploadResult;
import com.kovil.catalog.internal.ProductBulkService;
import com.kovil.shared.security.Actor;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Excel bulk registration: download the template, upload a filled sheet. */
@RestController
@RequestMapping("/v1/seller/products/bulk")
public class SellerProductBulkController {

  private static final String WRITE = "hasAuthority('" + CatalogPermissions.PRODUCT_WRITE + "')";
  private static final MediaType XLSX =
      MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

  private final ProductBulkService bulk;

  public SellerProductBulkController(ProductBulkService bulk) {
    this.bulk = bulk;
  }

  @GetMapping("/template")
  @PreAuthorize(WRITE)
  public ResponseEntity<byte[]> template() {
    return ResponseEntity.ok()
        .contentType(XLSX)
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"kovil-products.xlsx\"")
        .body(ProductBulkService.template());
  }

  /** 201 with the created DRAFT ids, or 422 with row errors and nothing created. */
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize(WRITE)
  public ResponseEntity<BulkUploadResult> upload(
      Authentication authentication, @RequestPart("file") MultipartFile file) throws IOException {
    BulkUploadResult result = bulk.upload(Actor.from(authentication).userId(), file.getBytes());
    HttpStatus status =
        result.errors().isEmpty() ? HttpStatus.CREATED : HttpStatus.UNPROCESSABLE_CONTENT;
    return ResponseEntity.status(status).body(result);
  }
}
