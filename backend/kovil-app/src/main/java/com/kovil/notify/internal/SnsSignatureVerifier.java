package com.kovil.notify.internal;

import com.kovil.shared.error.ProblemException;
import com.kovil.shared.http.OutboundTimeouts;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Verifies AWS SNS message signatures (SignatureVersion 1 = SHA1withRSA, 2 = SHA256withRSA) per the
 * SNS signing docs. Rejects other topics, messages older than one hour, and reused MessageIds.
 * shortcut: replay guard and cert cache are per instance, not shared across nodes; move to a shared
 * store before running several app nodes against one topic.
 */
@Component
class SnsSignatureVerifier {

  static final Duration MAX_AGE = Duration.ofHours(1);
  private static final Duration CERT_TTL = Duration.ofHours(24);
  private static final Pattern SNS_HOST = Pattern.compile("^sns\\.[a-z0-9-]+\\.amazonaws\\.com$");
  private static final Pattern CERT_PATH =
      Pattern.compile("^/SimpleNotificationService-[A-Za-z0-9]+\\.pem$");
  private static final List<String> NOTIFICATION_FIELDS =
      List.of("Message", "MessageId", "Subject", "Timestamp", "TopicArn", "Type");
  private static final List<String> CONFIRMATION_FIELDS =
      List.of("Message", "MessageId", "SubscribeURL", "Timestamp", "Token", "TopicArn", "Type");
  private static final HttpClient HTTP =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  private static final Logger LOG = LoggerFactory.getLogger(SnsSignatureVerifier.class);

  /** Downloads the signing certificate; a seam so tests avoid the network. */
  @FunctionalInterface
  interface CertFetcher {
    byte[] fetch(URI uri) throws IOException, InterruptedException;
  }

  private record CachedKey(PublicKey key, Instant expiresAt) {}

  private final String topicArn;
  private final Clock clock;
  private final CertFetcher fetcher;
  private final Map<String, CachedKey> certs = new ConcurrentHashMap<>();
  private final Map<String, Instant> seenIds = new ConcurrentHashMap<>();

  @Autowired
  SnsSignatureVerifier(@Value("${kovil.notify.email.sns-topic-arn:}") String topicArn) {
    this(topicArn, Clock.systemUTC(), SnsSignatureVerifier::fetchCert);
  }

  SnsSignatureVerifier(String topicArn, Clock clock, CertFetcher fetcher) {
    this.topicArn = topicArn;
    this.clock = clock;
    this.fetcher = fetcher;
  }

  /** True when the URI is an https URL on an SNS endpoint host. */
  static boolean isSnsHttps(URI uri) {
    return "https".equals(uri.getScheme())
        && uri.getHost() != null
        && SNS_HOST.matcher(uri.getHost()).matches();
  }

  /**
   * Throws 403 unless the envelope is a fresh, correctly signed, first-seen message for our topic.
   */
  void verify(JsonNode envelope) {
    String type = text(envelope, "Type");
    List<String> fields = fieldsFor(type);
    if (topicArn.isBlank() || !topicArn.equals(text(envelope, "TopicArn"))) {
      throw reject("topic");
    }
    Instant now = clock.instant();
    Instant timestamp = timestamp(envelope);
    if (Duration.between(timestamp, now).abs().compareTo(MAX_AGE) > 0) {
      throw reject("stale");
    }
    String messageId = text(envelope, "MessageId");
    if (messageId.isEmpty()) {
      throw reject("message id");
    }
    String algorithm = algorithm(text(envelope, "SignatureVersion"));
    byte[] signature = decodeSignature(text(envelope, "Signature"));
    PublicKey key = publicKey(certUri(envelope), now);
    if (!signatureMatches(algorithm, key, canonical(envelope, fields), signature)) {
      throw reject("signature");
    }
    markSeen(messageId, timestamp.plus(MAX_AGE), now);
  }

  private static ProblemException reject(String reason) {
    LOG.debug("sns message rejected: {}", reason);
    return ProblemException.forbidden("sns message rejected");
  }

  private static List<String> fieldsFor(String type) {
    return switch (type) {
      case SesEventHandler.NOTIFICATION -> NOTIFICATION_FIELDS;
      case SesEventHandler.CONFIRMATION -> CONFIRMATION_FIELDS;
      default -> throw reject("type");
    };
  }

  private static String text(JsonNode envelope, String field) {
    return envelope.path(field).asString("");
  }

  private static Instant timestamp(JsonNode envelope) {
    try {
      return Instant.parse(text(envelope, "Timestamp"));
    } catch (DateTimeParseException e) {
      throw reject("timestamp");
    }
  }

  private static String algorithm(String version) {
    return switch (version) {
      case "1" -> "SHA1withRSA";
      case "2" -> "SHA256withRSA";
      default -> throw reject("signature version");
    };
  }

  private static byte[] decodeSignature(String encoded) {
    try {
      return Base64.getDecoder().decode(encoded);
    } catch (IllegalArgumentException e) {
      throw reject("signature encoding");
    }
  }

  /** Canonical string per AWS docs: each present field as name, newline, value, newline. */
  private static String canonical(JsonNode envelope, List<String> fields) {
    StringBuilder sb = new StringBuilder();
    for (String field : fields) {
      JsonNode value = envelope.path(field);
      if (!value.isMissingNode()) {
        sb.append(field).append('\n').append(value.asString("")).append('\n');
      }
    }
    return sb.toString();
  }

  private static boolean signatureMatches(
      String algorithm, PublicKey key, String data, byte[] signature) {
    try {
      Signature verifier = Signature.getInstance(algorithm);
      verifier.initVerify(key);
      verifier.update(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      return verifier.verify(signature);
    } catch (GeneralSecurityException e) {
      return false;
    }
  }

  private static URI certUri(JsonNode envelope) {
    try {
      URI uri = new URI(text(envelope, "SigningCertURL"));
      String path = uri.getPath();
      if (isSnsHttps(uri) && path != null && CERT_PATH.matcher(path).matches()) {
        return uri;
      }
    } catch (URISyntaxException e) {
      LOG.debug("unparseable SigningCertURL", e);
    }
    throw reject("cert url");
  }

  private PublicKey publicKey(URI uri, Instant now) {
    String key = uri.toString();
    CachedKey cached = certs.get(key);
    if (cached != null && cached.expiresAt().isAfter(now)) {
      return cached.key();
    }
    PublicKey loaded = loadKey(uri, now);
    certs.put(key, new CachedKey(loaded, now.plus(CERT_TTL)));
    return loaded;
  }

  private PublicKey loadKey(URI uri, Instant now) {
    try {
      byte[] der = fetcher.fetch(uri);
      X509Certificate cert =
          (X509Certificate)
              CertificateFactory.getInstance("X.509")
                  .generateCertificate(new ByteArrayInputStream(der));
      cert.checkValidity(Date.from(now));
      return cert.getPublicKey();
    } catch (IOException e) {
      throw new ProblemException(HttpStatus.BAD_GATEWAY, "SNS_CERT_FAILED", "cert unavailable");
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ProblemException(HttpStatus.BAD_GATEWAY, "SNS_CERT_FAILED", "interrupted");
    } catch (GeneralSecurityException e) {
      throw reject("cert invalid");
    }
  }

  private void markSeen(String messageId, Instant expiresAt, Instant now) {
    seenIds.values().removeIf(expiry -> expiry.isBefore(now));
    if (seenIds.putIfAbsent(messageId, expiresAt) != null) {
      throw reject("replay");
    }
  }

  private static byte[] fetchCert(URI uri) throws IOException, InterruptedException {
    HttpResponse<byte[]> res =
        HTTP.send(
            HttpRequest.newBuilder(uri).timeout(OutboundTimeouts.READ).GET().build(),
            HttpResponse.BodyHandlers.ofByteArray());
    if (res.statusCode() != HttpStatus.OK.value()) {
      throw new IOException("cert status " + res.statusCode());
    }
    return res.body();
  }
}
