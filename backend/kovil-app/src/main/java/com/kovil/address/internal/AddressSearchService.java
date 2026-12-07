package com.kovil.address.internal;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.kovil.address.api.AddressDtos.CandidateView;
import com.kovil.address.api.AddressLang;
import com.kovil.address.api.AddressSearchPort;
import com.kovil.address.api.AddressSearchUnavailableException;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import java.time.Duration;
import java.util.List;
import org.springframework.stereotype.Service;

/** Validates, rate limits per caller, and caches provider results for 24 h. */
@Service
public class AddressSearchService {

  static final RateRule SEARCH_RULE = new RateRule("address.search", 30, Duration.ofMinutes(1));
  private static final long MAX_CACHED_QUERIES = 5_000L;
  private static final Duration CACHE_TTL = Duration.ofHours(24);

  private final AddressSearchPort provider;
  private final RateLimiter rateLimiter;
  private final Cache<String, List<CandidateView>> cache =
      Caffeine.newBuilder().maximumSize(MAX_CACHED_QUERIES).expireAfterWrite(CACHE_TTL).build();

  AddressSearchService(AddressSearchPort provider, RateLimiter rateLimiter) {
    this.provider = provider;
    this.rateLimiter = rateLimiter;
  }

  public List<CandidateView> search(
      long userId, String rawKeyword, String rawLang, int page, int size) {
    String keyword = AddressValidator.keyword(rawKeyword);
    AddressLang lang = AddressValidator.lang(rawLang);
    AddressValidator.checkPaging(page, size);
    rateLimiter.consume(String.valueOf(userId), SEARCH_RULE);
    String key = lang + "|" + page + "|" + size + "|" + keyword;
    try {
      return cache.get(key, k -> provider.search(lang, keyword, page, size));
    } catch (AddressSearchUnavailableException e) {
      throw AddressErrors.searchUnavailable();
    }
  }
}
