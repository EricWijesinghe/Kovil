package com.kovil.privacy.api;

import static com.kovil.privacy.api.PrivacyPermissions.POLICY_WRITE;
import static com.kovil.privacy.api.PrivacyPermissions.RETENTION_READ;
import static com.kovil.privacy.api.PrivacyPermissions.TRANSFER_READ;
import static com.kovil.privacy.api.PrivacyPermissions.TRANSFER_WRITE;

import com.kovil.privacy.api.PrivacyDtos.DisclosureRequest;
import com.kovil.privacy.api.PrivacyDtos.DocumentView;
import com.kovil.privacy.api.PrivacyDtos.PublishRequest;
import com.kovil.privacy.api.PrivacyDtos.RetentionRuleView;
import com.kovil.privacy.api.PrivacyDtos.TransferView;
import com.kovil.privacy.internal.PolicyService;
import com.kovil.privacy.internal.RetentionRuleRepository;
import com.kovil.privacy.internal.TransferRegister;
import com.kovil.shared.security.Principals;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Staff PIPA tooling: document versions, 국외이전 register and retention rules. */
@RestController
@RequestMapping("/v1/admin/privacy")
public class PrivacyAdminController {

  private final PolicyService policies;
  private final TransferRegister transfers;
  private final RetentionRuleRepository rules;

  public PrivacyAdminController(
      PolicyService policies, TransferRegister transfers, RetentionRuleRepository rules) {
    this.policies = policies;
    this.transfers = transfers;
    this.rules = rules;
  }

  @GetMapping("/documents")
  @PreAuthorize("hasAuthority('" + POLICY_WRITE + "')")
  public List<DocumentView> documents() {
    return policies.all();
  }

  @PostMapping("/documents")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasAuthority('" + POLICY_WRITE + "')")
  public DocumentView publish(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PublishRequest body) {
    return policies.publish(Principals.publicId(jwt), body);
  }

  @GetMapping("/transfers")
  @PreAuthorize("hasAuthority('" + TRANSFER_READ + "')")
  public List<TransferView> transfers() {
    return transfers.list();
  }

  @PostMapping("/transfers/disclosures")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("hasAuthority('" + TRANSFER_WRITE + "')")
  public void disclose(@Valid @RequestBody DisclosureRequest body) {
    transfers.disclose(body.vendor(), body.contractRef());
  }

  @GetMapping("/retention-rules")
  @PreAuthorize("hasAuthority('" + RETENTION_READ + "')")
  public List<RetentionRuleView> retentionRules() {
    return rules.all();
  }
}
