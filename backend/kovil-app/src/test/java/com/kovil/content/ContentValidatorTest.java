package com.kovil.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ContentValidatorTest {

  private final ContentValidator validator = new ContentValidator(Set.of("cdn.kovil.com"));
  private static final Map<String, String> TITLE = Map.of("en", "Hello");

  private static Map<String, List<Map<String, Object>>> body(Map<String, Object> block) {
    return Map.of("en", List.of(block));
  }

  @Test
  void validPageHasNoViolations() {
    Map<String, List<Map<String, Object>>> body =
        body(Map.of("type", "paragraph", "text", "Welcome to KOVIL"));
    assertThat(validator.violations("BLOG", "welcome-kovil", TITLE, body, Map.of())).isEmpty();
  }

  @Test
  void rejectsBadSlugAndKind() {
    Map<String, List<Map<String, Object>>> body = body(Map.of("type", "paragraph", "text", "x"));
    assertThat(validator.violations("BLOG", "Bad Slug!", TITLE, body, Map.of())).isNotEmpty();
    assertThat(validator.violations("BLOGG", "ok", TITLE, body, Map.of())).isNotEmpty();
    assertThat(validator.violations("BLOG", "--", TITLE, body, Map.of())).isNotEmpty();
  }

  @Test
  void rejectsRawHtmlBlockTypes() {
    assertThat(validator.blockViolations(Map.of("type", "html", "text", "<script>"))).isNotEmpty();
    assertThat(validator.blockViolations(Map.of("text", "no type"))).isNotEmpty();
    assertThat(validator.blockViolations(null)).isNotEmpty();
  }

  @Test
  void imageAndLinkFollowUrlPolicy() {
    assertThat(
            validator.blockViolations(
                Map.of("type", "image", "alt", "a", "src", "https://cdn.kovil.com/a.png")))
        .isEmpty();
    assertThat(
            validator.blockViolations(
                Map.of("type", "image", "alt", "a", "src", "https://evil.example/a.png")))
        .isNotEmpty();
    assertThat(
            validator.blockViolations(
                Map.of("type", "link", "label", "go", "href", "javascript:alert(1)")))
        .isNotEmpty();
    assertThat(
            validator.blockViolations(
                Map.of("type", "link", "label", "go", "href", "https://kovil.example/x")))
        .isEmpty();
  }

  @Test
  void seoLengthsEnforced() {
    Map<String, List<Map<String, Object>>> body = body(Map.of("type", "paragraph", "text", "x"));
    String longTitle = "t".repeat(ContentValidator.MAX_SEO_TITLE + 1);
    assertThat(validator.violations("NEWS", "news-1", TITLE, body, Map.of("title", longTitle)))
        .isNotEmpty();
  }

  @Test
  void rejectsInvalidLocaleKey() {
    Map<String, List<Map<String, Object>>> body =
        Map.of("EN-us!", List.of(Map.of("type", "paragraph", "text", "x")));
    assertThat(validator.violations("LANDING", "land", Map.of("EN-us!", "x"), body, Map.of()))
        .isNotEmpty();
  }
}
