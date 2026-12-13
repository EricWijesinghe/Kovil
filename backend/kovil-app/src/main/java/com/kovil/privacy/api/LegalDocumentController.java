package com.kovil.privacy.api;

import com.kovil.privacy.api.PrivacyDtos.DocumentView;
import com.kovil.privacy.internal.PolicyService;
import com.kovil.privacy.internal.PolicyService.Audience;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public legal texts behind the "보기" links: buyer documents (signup, settings) and seller documents
 * (seller terms screen). Published by staff through /v1/admin/privacy/documents.
 */
@RestController
@RequestMapping("/v1/legal")
public class LegalDocumentController {

  private final PolicyService policies;

  public LegalDocumentController(PolicyService policies) {
    this.policies = policies;
  }

  /** Current documents for {@code audience} (customer or seller); empty until one is published. */
  @GetMapping("/documents/current")
  @PreAuthorize("permitAll()")
  public List<DocumentView> current(@RequestParam(defaultValue = "customer") String audience) {
    return policies.current(audience(audience));
  }

  static Audience audience(String raw) {
    return switch (raw.strip().toLowerCase(Locale.ROOT)) {
      case "customer" -> Audience.CUSTOMER;
      case "seller" -> Audience.SELLER;
      default ->
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              ErrorCode.VALIDATION_FAILED,
              "audience is customer or seller");
    };
  }
}
