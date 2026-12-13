package com.kovil.translation.internal;

import com.kovil.system.api.IntegrationCredentials;
import com.kovil.system.api.IntegrationProbe.ProbeResult;
import com.kovil.translation.api.TranslationProvider;
import com.kovil.translation.api.TranslationProviderException;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Text translation through the vendor the developer picks in the console ({@code
 * integrations.translation.provider}: deepl or google) with the console API key, read per call so a
 * key or vendor change needs no restart. Dormant (pipeline returns the original) until both are
 * set. Placeholder tokens are wrapped in no-translate markup. Errors never echo the key or body.
 */
final class ConsoleTranslationProvider implements TranslationProvider {

  static final String VENDOR = "translation";
  static final String PROVIDER = "integrations.translation.provider";
  static final String API_KEY = "integrations.translation.api_key";
  static final String DEEPL = "deepl";
  static final String GOOGLE = "google";
  private static final Duration TIMEOUT = Duration.ofSeconds(8);
  private static final int HTTP_OK = 200;
  private static final int HTTP_UNAUTHORIZED = 401;
  private static final int HTTP_FORBIDDEN = 403;
  private static final Pattern TOKEN = Pattern.compile("\\[\\[P\\d+]]");
  private static final String DEEPL_FREE_SUFFIX = ":fx";

  /** DeepL target codes for the app locales it supports; the rest fall back to the original. */
  private static final Map<String, String> DEEPL_TARGETS =
      Map.ofEntries(
          Map.entry("en", "EN-US"),
          Map.entry("ko", "KO"),
          Map.entry("ja", "JA"),
          Map.entry("zh-Hans", "ZH-HANS"),
          Map.entry("vi", "VI"),
          Map.entry("th", "TH"),
          Map.entry("ru", "RU"),
          Map.entry("ar", "AR"),
          Map.entry("id", "ID"));

  private static final Map<String, String> GOOGLE_TARGETS = Map.of("zh-Hans", "zh-CN");

  private final IntegrationCredentials credentials;
  private final ObjectMapper json;
  private final String deeplBaseOverride;
  private final String googleBase;
  private final HttpClient http;

  ConsoleTranslationProvider(
      IntegrationCredentials credentials,
      ObjectMapper json,
      String deeplBaseOverride,
      String googleBase) {
    this.credentials = credentials;
    this.json = json;
    this.deeplBaseOverride = blankToNull(deeplBaseOverride);
    this.googleBase =
        blankToNull(googleBase) == null ? "https://translation.googleapis.com" : googleBase;
    this.http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
  }

  @Override
  public boolean enabled() {
    return vendor().isPresent() && key().isPresent();
  }

  @Override
  public String translate(String text, String targetLocale) {
    String vendor = vendor().orElseThrow(() -> failure("translation vendor not configured"));
    String key = key().orElseThrow(() -> failure("translation key not configured"));
    return DEEPL.equals(vendor) ? deepl(key, text, targetLocale) : google(key, text, targetLocale);
  }

  /** Test connection: a read-only call that needs a valid key. */
  ProbeResult probe() {
    Optional<String> vendor = vendor();
    Optional<String> key = key();
    if (vendor.isEmpty() || key.isEmpty()) {
      return ProbeResult.notConfigured();
    }
    HttpRequest request =
        DEEPL.equals(vendor.get())
            ? HttpRequest.newBuilder(
                    URI.create(deeplHost(key.get(), deeplBaseOverride) + "/v2/usage"))
                .header("Authorization", "DeepL-Auth-Key " + key.get())
                .timeout(TIMEOUT)
                .GET()
                .build()
            : HttpRequest.newBuilder(
                    URI.create(
                        googleBase + "/language/translate/v2/languages?key=" + enc(key.get())))
                .timeout(TIMEOUT)
                .GET()
                .build();
    try {
      int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
      if (status == HTTP_OK) {
        return ProbeResult.passed();
      }
      return status == HTTP_UNAUTHORIZED || status == HTTP_FORBIDDEN || status == 400
          ? ProbeResult.rejected()
          : ProbeResult.unreachable();
    } catch (IOException e) {
      return ProbeResult.unreachable();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return ProbeResult.unreachable();
    }
  }

  boolean configured() {
    return enabled();
  }

  private String deepl(String key, String text, String locale) {
    String target = DEEPL_TARGETS.get(locale);
    if (target == null) {
      throw failure("deepl does not support " + locale);
    }
    String marked = wrapTokens(xmlEscape(text), "<k>", "</k>");
    Map<String, Object> body =
        Map.of(
            "text",
            List.of(marked),
            "target_lang",
            target,
            "tag_handling",
            "xml",
            "ignore_tags",
            List.of("k"));
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(deeplHost(key, deeplBaseOverride) + "/v2/translate"))
            .header("Authorization", "DeepL-Auth-Key " + key)
            .header("Content-Type", "application/json")
            .timeout(TIMEOUT)
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
            .build();
    JsonNode out = send(request, "deepl").path("translations").path(0).path("text");
    return unwrap(out, "<k>", "</k>");
  }

  private String google(String key, String text, String locale) {
    String target = GOOGLE_TARGETS.getOrDefault(locale, locale);
    String marked = wrapTokens(xmlEscape(text), "<span translate=\"no\">", "</span>");
    Map<String, Object> body = Map.of("q", List.of(marked), "target", target, "format", "html");
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(googleBase + "/language/translate/v2?key=" + enc(key)))
            .header("Content-Type", "application/json")
            .timeout(TIMEOUT)
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
            .build();
    JsonNode out =
        send(request, "google").path("data").path("translations").path(0).path("translatedText");
    return unwrap(out, "<span translate=\"no\">", "</span>");
  }

  private JsonNode send(HttpRequest request, String vendor) {
    try {
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != HTTP_OK) {
        throw failure(vendor + " status " + response.statusCode());
      }
      return json.readTree(response.body());
    } catch (IOException | JacksonException e) {
      throw new TranslationProviderException(vendor + " unavailable", null);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new TranslationProviderException(vendor + " interrupted", null);
    }
  }

  private static String unwrap(JsonNode node, String open, String close) {
    if (!node.isString()) {
      throw failure("translation response had no text");
    }
    return htmlUnescape(node.asString().replace(open, "").replace(close, ""));
  }

  private static String wrapTokens(String text, String open, String close) {
    Matcher m = TOKEN.matcher(text);
    return m.replaceAll(r -> Matcher.quoteReplacement(open + r.group() + close));
  }

  static String deeplHost(String key, String override) {
    if (override != null) {
      return override;
    }
    return key.endsWith(DEEPL_FREE_SUFFIX) ? "https://api-free.deepl.com" : "https://api.deepl.com";
  }

  private Optional<String> vendor() {
    if (!credentials.enabled(VENDOR)) {
      return Optional.empty();
    }
    return credentials.text(PROVIDER).filter(v -> DEEPL.equals(v) || GOOGLE.equals(v));
  }

  private Optional<String> key() {
    return credentials.secret(API_KEY);
  }

  private static String xmlEscape(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }

  private static String htmlUnescape(String s) {
    return s.replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&#x27;", "'")
        .replace("&amp;", "&");
  }

  private static String enc(String v) {
    return URLEncoder.encode(v, StandardCharsets.UTF_8);
  }

  private static String blankToNull(String v) {
    return v == null || v.isBlank() ? null : v.strip();
  }

  private static TranslationProviderException failure(String message) {
    return new TranslationProviderException(message, null);
  }
}
