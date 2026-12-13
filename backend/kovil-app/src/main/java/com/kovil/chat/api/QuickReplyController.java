package com.kovil.chat.api;

import com.kovil.chat.api.QuickReplyDtos.CreateQuickReplyRequest;
import com.kovil.chat.api.QuickReplyDtos.QuickReplyView;
import com.kovil.chat.internal.QuickReplyService;
import com.kovil.shared.security.Actor;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seller's saved chat replies (S-26). Seller membership is checked in QuickReplyService through
 * SellerAccessGuard: chat:read/chat:write are customer grants, so they cannot guard a seller route.
 */
@RestController
@RequestMapping("/v1/seller/quick-replies")
public class QuickReplyController {

  private static final String SELLER_CHECKED_IN_SERVICE = "isAuthenticated()";

  private final QuickReplyService service;

  public QuickReplyController(QuickReplyService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(SELLER_CHECKED_IN_SERVICE)
  public List<QuickReplyView> list(Authentication authentication) {
    return service.list(Actor.from(authentication).userId());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(SELLER_CHECKED_IN_SERVICE)
  public QuickReplyView add(
      Authentication authentication, @Valid @RequestBody CreateQuickReplyRequest request) {
    return service.add(Actor.from(authentication).userId(), request);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(SELLER_CHECKED_IN_SERVICE)
  public void delete(Authentication authentication, @PathVariable("id") UUID id) {
    service.delete(Actor.from(authentication).userId(), id);
  }
}
