package com.kovil.analytics.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PendingCatalogTest {

  @TempDir Path dir;

  @Test
  void flattensNestedFragmentsToDottedKeysAndIgnoresOtherLocales() throws IOException {
    Files.writeString(dir.resolve("rm.en.json"), "{\"rm\":{\"cancel\":\"Cancel\"}}");
    Files.writeString(dir.resolve("shop.en.json"), "{\"a\":{\"b\":{\"c\":\"Deep\"}}}");
    Files.writeString(dir.resolve("rm.ko.json"), "{\"rm\":{\"cancel\":\"취소\"}}");

    assertThat(new PendingCatalog(dir.toString()).sourceByKey())
        .containsExactly(
            java.util.Map.entry("a.b.c", "Deep"), java.util.Map.entry("rm.cancel", "Cancel"));
  }

  @Test
  void missingDirectoryYieldsNoKeys() {
    assertThat(new PendingCatalog(dir.resolve("absent").toString()).sourceByKey()).isEmpty();
  }

  @Test
  void duplicateKeyAcrossFragmentsFailsLoudly() throws IOException {
    Files.writeString(dir.resolve("a.en.json"), "{\"x\":\"one\"}");
    Files.writeString(dir.resolve("b.en.json"), "{\"x\":\"two\"}");

    assertThatThrownBy(() -> new PendingCatalog(dir.toString()).sourceByKey())
        .isInstanceOf(IllegalStateException.class);
  }
}
