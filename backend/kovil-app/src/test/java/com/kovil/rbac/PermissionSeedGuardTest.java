package com.kovil.rbac;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Every permission string checked by @PreAuthorize must be granted to some role by a migration. */
class PermissionSeedGuardTest {

  private static final Path MAIN = Path.of("src/main/java");
  private static final Pattern AUTHORITY_CALL =
      Pattern.compile("has(?:Any)?Authority\\(([^)]*)\\)");
  private static final Pattern LITERAL = Pattern.compile("'([a-z]+(?::[a-z]+)+)'");

  @Test
  void everyPreAuthorizePermissionIsGrantedByAMigration() throws Exception {
    Set<String> used = new TreeSet<>();
    used.addAll(literalAuthorities());
    used.addAll(permissionConstants());
    Set<String> granted = new TreeSet<>();
    MigrationSeeds.grants().values().forEach(granted::addAll);

    assertThat(used).contains("order:place", "payout:approve", "setting:critical:write");
    Set<String> ungranted = new TreeSet<>(used);
    ungranted.removeAll(granted);
    assertThat(ungranted).as("permissions with no role_permission grant").isEmpty();
  }

  /** Literal codes inside hasAuthority(...) / hasAnyAuthority(...) calls. */
  private static Set<String> literalAuthorities() throws IOException {
    Set<String> out = new TreeSet<>();
    for (String src : javaSources()) {
      Matcher call = AUTHORITY_CALL.matcher(src);
      while (call.find()) {
        Matcher lit = LITERAL.matcher(call.group(1));
        while (lit.find()) {
          out.add(lit.group(1));
        }
      }
    }
    return out;
  }

  /** Constants of every *Permissions class; constant references in annotations resolve here. */
  private static Set<String> permissionConstants() throws IOException {
    Set<String> out = new TreeSet<>();
    try (Stream<Path> files = Files.walk(MAIN)) {
      for (Path file :
          files.filter(p -> p.getFileName().toString().endsWith("Permissions.java")).toList()) {
        for (Field f : Class.forName(fqcn(file)).getFields()) {
          if (Modifier.isStatic(f.getModifiers()) && f.getType() == String.class) {
            out.add((String) f.get(null));
          }
        }
      }
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
    return out;
  }

  private static String fqcn(Path file) {
    String rel = MAIN.relativize(file).toString();
    return rel.substring(0, rel.length() - ".java".length()).replace('\\', '.').replace('/', '.');
  }

  private static Set<String> javaSources() throws IOException {
    Set<String> out = new TreeSet<>();
    try (Stream<Path> files = Files.walk(MAIN)) {
      for (Path p : files.filter(x -> x.toString().endsWith(".java")).toList()) {
        out.add(Files.readString(p, StandardCharsets.UTF_8));
      }
    }
    return out;
  }
}
