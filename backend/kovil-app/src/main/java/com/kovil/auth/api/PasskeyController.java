package com.kovil.auth.api;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Passkey stubs. Every route returns 501 until T01-06 ships; the paths are fixed by the contract.
 */
@RestController
public class PasskeyController {

  static final String TODO = "Passkey login is not enabled (tracked in T01-06)";

  @PostMapping("/v1/auth/passkeys")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<Void> register() {
    throw new ApiException(HttpStatus.NOT_IMPLEMENTED, ErrorCode.NOT_IMPLEMENTED, TODO);
  }

  @PostMapping("/v1/auth/passkeys/assertion")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> assertCustomer() {
    throw new ApiException(HttpStatus.NOT_IMPLEMENTED, ErrorCode.NOT_IMPLEMENTED, TODO);
  }

  @PostMapping("/v1/admin/auth/passkey")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Void> assertStaff() {
    throw new ApiException(HttpStatus.NOT_IMPLEMENTED, ErrorCode.NOT_IMPLEMENTED, TODO);
  }
}
