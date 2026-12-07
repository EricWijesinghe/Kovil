package com.kovil.shared.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Fails when an outbound client is built without a timeout. Scans main sources for the construction
 * patterns each client type needs; a file that builds the client must also set the timeout.
 */
class OutboundTimeoutsTest {

  private static final Path MAIN = Path.of("src/main/java");

  @Test
  void javaHttpClientsSetConnectTimeout() throws IOException {
    assertFileRule("HttpClient.newBuilder(", "connectTimeout(");
  }

  @Test
  void javaHttpRequestsSetReadTimeout() throws IOException {
    assertFileRule("HttpRequest.newBuilder(", ".timeout(");
  }

  @Test
  void awsSdkClientsSetOverrideConfiguration() throws IOException {
    for (String builder :
        List.of(
            "SesV2Client.builder()",
            "S3Client.builder()",
            "SqsClient.builder()",
            "BedrockRuntimeClient.builder()")) {
      assertFileRule(builder, "overrideConfiguration(");
    }
  }

  @Test
  void noTimeoutlessRestTemplateOrStaticRestClient() throws IOException {
    for (String forbidden : List.of("RestClient.create(", "new RestTemplate(")) {
      assertThat(filesContaining(forbidden)).as(forbidden).isEmpty();
    }
  }

  private static void assertFileRule(String construction, String timeoutToken) throws IOException {
    List<String> missing =
        filesContaining(construction).stream()
            .filter(path -> !read(path).contains(timeoutToken))
            .map(Path::toString)
            .toList();
    assertThat(missing).as("%s without %s", construction, timeoutToken).isEmpty();
  }

  private static List<Path> filesContaining(String token) throws IOException {
    try (Stream<Path> files = Files.walk(MAIN)) {
      return files
          .filter(p -> p.toString().endsWith(".java"))
          .filter(p -> read(p).contains(token))
          .toList();
    }
  }

  private static String read(Path path) {
    try {
      return Files.readString(path, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }
}
