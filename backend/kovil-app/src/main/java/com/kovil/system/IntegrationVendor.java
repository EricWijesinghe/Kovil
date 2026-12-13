package com.kovil.system;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** The providers the control center manages. Field keys come from the registry (spec 2.18). */
public enum IntegrationVendor {
  TOSS("toss", "Toss Payments", List.of("secret_key")),
  SOLAPI("solapi", "SOLAPI (SMS, AlimTalk)", List.of("api_key", "api_secret", "sender")),
  JUSO("juso", "juso.go.kr address search", List.of("confm_key")),
  MAPS("maps", "Kakao Local (geocoding)", List.of("kakao_api_key")),
  KAKAO_LOGIN("kakao_login", "Kakao Login (OIDC)", List.of("client_id", "client_secret")),
  GOOGLE_LOGIN(
      "google_login",
      "Google Login (OIDC)",
      List.of("client_id", "ios_client_id", "android_client_id")),
  APPLE_LOGIN("apple_login", "Sign in with Apple (OIDC)", List.of("client_id")),
  TURNSTILE("turnstile", "Cloudflare Turnstile", List.of("site_key", "secret_key")),
  TRANSLATION("translation", "Translation API", List.of("provider", "api_key")),
  EMAIL("email", "Email (AWS SES)", List.of("from")),
  STORAGE("storage", "Object storage (S3)", List.of()),
  PUSH("push", "Push (Expo)", List.of()),
  DELIVERY_TRACKER(
      "delivery_tracker",
      "Delivery tracking (Delivery Tracker)",
      List.of("client_id", "client_secret"));

  private static final String PREFIX = "integrations.";

  private final String id;
  private final String label;
  private final List<String> requiredFields;

  IntegrationVendor(String id, String label, List<String> requiredFields) {
    this.id = id;
    this.label = label;
    this.requiredFields = requiredFields;
  }

  public String id() {
    return id;
  }

  public String label() {
    return label;
  }

  /** Field names that must be present before the provider can run. */
  public List<String> requiredFields() {
    return requiredFields;
  }

  public String key(String field) {
    return PREFIX + id + "." + field;
  }

  public static Optional<IntegrationVendor> of(String id) {
    return Arrays.stream(values()).filter(v -> v.id.equals(id)).findFirst();
  }
}
