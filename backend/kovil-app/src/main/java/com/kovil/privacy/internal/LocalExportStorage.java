package com.kovil.privacy.internal;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Dev and test adapter. Never active under the prod profile. */
@Component
@Profile("!prod")
@ConditionalOnProperty(prefix = "kovil.privacy.export", name = "storage", havingValue = "local")
class LocalExportStorage implements ExportStorage {

  private final Path root;

  LocalExportStorage(@Value("${kovil.privacy.export.local-dir:build/privacy-exports}") String dir) {
    this.root = Path.of(dir).toAbsolutePath().normalize();
  }

  @Override
  public void put(String key, byte[] body) {
    Path target = resolve(key);
    try {
      Files.createDirectories(target.getParent());
      Files.write(target, body);
    } catch (IOException e) {
      throw new UncheckedIOException("export write failed", e);
    }
  }

  @Override
  public byte[] get(String key) {
    try {
      return Files.readAllBytes(resolve(key));
    } catch (IOException e) {
      throw new UncheckedIOException("export read failed", e);
    }
  }

  private Path resolve(String key) {
    Path target = root.resolve(key).normalize();
    if (!target.startsWith(root)) {
      throw new IllegalArgumentException("export key escapes root");
    }
    return target;
  }
}
