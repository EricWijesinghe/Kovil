package com.kovil.analytics.internal;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * English source strings from the pending locale fragments (packages/i18n/locales/pending/*.en.json),
 * flattened to dotted key paths. Missing directory yields no keys.
 */
// shortcut: reads the fragment directory from disk, so prod images without the repo export nothing;
// move the fragments onto the classpath or a bucket before a deployed console needs this.
@Component
class PendingCatalog {

  private static final String SUFFIX = ".en.json";

  private final Path dir;
  private final ObjectMapper mapper = new ObjectMapper();

  PendingCatalog(
      @Value("${kovil.i18n.pending-dir:../../packages/i18n/locales/pending}") String dir) {
    this.dir = Path.of(dir);
  }

  /** Sorted by key path. Duplicate key paths across fragments fail loudly. */
  Map<String, String> sourceByKey() {
    Map<String, String> out = new TreeMap<>();
    if (!Files.isDirectory(dir)) {
      return out;
    }
    try (Stream<Path> files = Files.list(dir)) {
      List<Path> fragments =
          files.filter(p -> p.getFileName().toString().endsWith(SUFFIX)).sorted().toList();
      for (Path file : fragments) {
        flatten("", mapper.readTree(file.toFile()), out);
      }
    } catch (IOException e) {
      throw new IllegalStateException("cannot read pending fragments", e);
    }
    return out;
  }

  private static void flatten(String prefix, JsonNode node, Map<String, String> out) {
    if (node.isObject()) {
      node.properties()
          .forEach(e -> flatten(join(prefix, e.getKey()), e.getValue(), out));
      return;
    }
    if (node.isString()) {
      if (out.put(prefix, node.asString()) != null) {
        throw new IllegalStateException("duplicate pending key: " + prefix);
      }
    }
  }

  private static String join(String prefix, String key) {
    return prefix.isEmpty() ? key : prefix + "." + key;
  }
}
