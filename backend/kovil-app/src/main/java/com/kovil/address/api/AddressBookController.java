package com.kovil.address.api;

import com.kovil.address.api.AddressDtos.AddressRequest;
import com.kovil.address.api.AddressDtos.AddressView;
import com.kovil.address.internal.AddressBookService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The caller's own address book. Every operation is scoped to the caller; other ids are 404. */
@RestController
@RequestMapping("/v1/me/addresses")
public class AddressBookController {

  private static final String MANAGE_AUTHORITY =
      "hasAuthority('" + AddressPermissions.MANAGE + "')";

  private final AddressBookService service;

  public AddressBookController(AddressBookService service) {
    this.service = service;
  }

  @GetMapping
  @PreAuthorize(MANAGE_AUTHORITY)
  public List<AddressView> list(Authentication authentication) {
    return service.list(Actor.from(authentication).userId());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(MANAGE_AUTHORITY)
  public AddressView create(
      Authentication authentication, @Valid @RequestBody AddressRequest request) {
    return service.create(Actor.from(authentication).userId(), request);
  }

  @GetMapping("/{id}")
  @PreAuthorize(MANAGE_AUTHORITY)
  public AddressView get(Authentication authentication, @PathVariable("id") UUID id) {
    return service.get(Actor.from(authentication).userId(), id);
  }

  @PutMapping("/{id}")
  @PreAuthorize(MANAGE_AUTHORITY)
  public AddressView update(
      Authentication authentication,
      @PathVariable("id") UUID id,
      @Valid @RequestBody AddressRequest request) {
    return service.update(Actor.from(authentication).userId(), id, request);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize(MANAGE_AUTHORITY)
  public void delete(Authentication authentication, @PathVariable("id") UUID id) {
    service.delete(Actor.from(authentication).userId(), id);
  }
}
