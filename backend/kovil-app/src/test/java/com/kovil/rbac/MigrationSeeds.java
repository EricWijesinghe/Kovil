package com.kovil.rbac;

import com.kovil.shared.security.Role;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Reads permission codes and role grants out of the Flyway migrations (test-only, no DB). */
public final class MigrationSeeds {

  private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
  private static final String CODE = "[a-z]+(?::[a-z]+)+";
  private static final String ROLE_NAMES =
      Arrays.stream(Role.values()).map(Enum::name).collect(Collectors.joining("|"));
  private static final Pattern PERMISSION_ROW = Pattern.compile("\\('(" + CODE + ")',\\s*'");
  private static final Pattern GRANT_ROW =
      Pattern.compile("\\('(" + ROLE_NAMES + ")',\\s*'(" + CODE + ")'\\)");
  private static final Pattern ALL_TO_ROLE =
      Pattern.compile("SELECT\\s+'(" + ROLE_NAMES + ")',\\s*code\\s+FROM permission");

  private MigrationSeeds() {}

  /** Every permission code inserted into the permission table. */
  public static Set<String> permissionCodes() {
    Set<String> codes = new TreeSet<>();
    Matcher m = PERMISSION_ROW.matcher(allMigrations());
    while (m.find()) {
      codes.add(m.group(1));
    }
    return codes;
  }

  /** Role to granted permission codes, as the migrations leave them. */
  public static Map<Role, Set<String>> grants() {
    String sql = allMigrations();
    Map<Role, Set<String>> grants = new HashMap<>();
    Matcher m = GRANT_ROW.matcher(sql);
    while (m.find()) {
      grants.computeIfAbsent(Role.valueOf(m.group(1)), r -> new TreeSet<>()).add(m.group(2));
    }
    Matcher all = ALL_TO_ROLE.matcher(sql);
    while (all.find()) {
      grants
          .computeIfAbsent(Role.valueOf(all.group(1)), r -> new TreeSet<>())
          .addAll(permissionCodes());
    }
    return grants;
  }

  private static String allMigrations() {
    try (Stream<Path> files = Files.list(MIGRATIONS)) {
      StringBuilder sb = new StringBuilder();
      files
          .filter(p -> p.getFileName().toString().endsWith(".sql"))
          .sorted()
          .forEach(p -> sb.append(read(p)).append('\n'));
      return sb.toString();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static String read(Path p) {
    try {
      return Files.readString(p, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
