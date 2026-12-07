package com.kovil.address.api;

import com.kovil.address.api.AddressDtos.CandidateView;
import com.kovil.address.internal.AddressSearchService;
import com.kovil.shared.security.Actor;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Road-address keyword search proxied to juso. Rate limited per caller. */
@RestController
@RequestMapping("/v1/address")
public class AddressSearchController {

  private final AddressSearchService service;

  public AddressSearchController(AddressSearchService service) {
    this.service = service;
  }

  @GetMapping("/search")
  @PreAuthorize("hasAuthority('" + AddressPermissions.SEARCH + "')")
  public List<CandidateView> search(
      Authentication authentication,
      @RequestParam("q") String keyword,
      @RequestParam(name = "lang", defaultValue = "KO") String lang,
      @RequestParam(name = "page", defaultValue = "1") int page,
      @RequestParam(name = "size", defaultValue = "10") int size) {
    return service.search(Actor.from(authentication).userId(), keyword, lang, page, size);
  }
}
