package com.kovil.address.api;

import com.kovil.address.api.AddressDtos.CandidateView;
import java.util.List;

/**
 * Port the address module calls for road-address candidates. The juso.go.kr adapter lives in
 * integration.juso and implements it, so the vendor depends on this module, not the reverse.
 */
public interface AddressSearchPort {

  /**
   * @throws AddressSearchUnavailableException when the provider is down, rejects the key, or its
   *     breaker is open
   */
  List<CandidateView> search(AddressLang lang, String keyword, int page, int pageSize);
}
