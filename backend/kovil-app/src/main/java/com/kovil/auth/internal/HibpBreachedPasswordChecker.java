package com.kovil.auth.internal;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * HIBP Pwned Passwords range API (k-anonymity). Only the first five SHA-1 hex characters are sent,
 * with Add-Padding so response size does not reveal the match. If HIBP is down or slow the check
 * allows the password, logs a warning and increments {@link #OUTAGE_METRIC}: an outage must not
 * block signup. A confirmed hit still rejects.
 */
@Component
@Profile("!local")
class HibpBreachedPasswordChecker implements BreachedPasswordChecker {

  private static final Logger LOG = LoggerFactory.getLogger(HibpBreachedPasswordChecker.class);
  private static final Duration TIMEOUT = Duration.ofSeconds(3);
  private static final int PREFIX_LENGTH = 5;
  private static final int HTTP_OK = 200;
  private static final long CACHE_MAX_PREFIXES = 256;
  private static final Duration CACHE_TTL = Duration.ofHours(1);
  static final String OUTAGE_METRIC = "kovil.auth.hibp.outage";

  private final URI rangeBase;
  private final HttpClient http;
  private final Cache<String, Set<String>> cache;
  private final Counter outages;

  HibpBreachedPasswordChecker(
      @Value("${kovil.hibp.base-url:https://api.pwnedpasswords.com}") String baseUrl,
      MeterRegistry meters) {
    this.rangeBase = URI.create(baseUrl + "/range/");
    this.outages = meters.counter(OUTAGE_METRIC);
    this.http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    this.cache =
        Caffeine.newBuilder().maximumSize(CACHE_MAX_PREFIXES).expireAfterWrite(CACHE_TTL).build();
  }

  @Override
  public boolean isBreached(String password) {
    String digest = sha1Hex(password);
    String prefix = digest.substring(0, PREFIX_LENGTH);
    String suffix = digest.substring(PREFIX_LENGTH);
    Set<String> range = cache.getIfPresent(prefix);
    if (range == null) {
      range = fetchRange(prefix);
      if (range == null) {
        // Advisory check: an outage allows the password (never cached, so the next call retries).
        return false;
      }
      cache.put(prefix, range);
    }
    return range.contains(suffix);
  }

  /** Returns the breached suffixes for a prefix, or null when HIBP cannot answer. */
  private Set<String> fetchRange(String prefix) {
    HttpRequest request =
        HttpRequest.newBuilder(rangeBase.resolve(prefix))
            .timeout(TIMEOUT)
            .header("Add-Padding", "true")
            .GET()
            .build();
    try {
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != HTTP_OK) {
        return recordOutage("status=" + response.statusCode());
      }
      return parseRange(response.body());
    } catch (IOException e) {
      return recordOutage("io=" + e.getClass().getSimpleName());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return recordOutage("interrupted");
    }
  }

  private Set<String> recordOutage(String reason) {
    outages.increment();
    LOG.warn("hibp.range unavailable ({}), allowing password", reason);
    return null;
  }

  /** Padding entries carry a count of 0 and are not breaches. */
  static Set<String> parseRange(String body) {
    return body.lines()
        .map(line -> line.split(":"))
        .filter(parts -> parts.length == 2 && !"0".equals(parts[1].trim()))
        .map(parts -> parts[0].trim().toUpperCase(Locale.ROOT))
        .collect(Collectors.toUnmodifiableSet());
  }

  static String sha1Hex(String password) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-1").digest(password.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().withUpperCase().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-1 unavailable", e);
    }
  }
}
