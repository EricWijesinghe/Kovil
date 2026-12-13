package com.kovil.seller;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Every handler method mapped under {@code /v1/seller/**}, read from the controller annotations on
 * the classpath. Shared by the static guard test, the role-grant and staff-access integration
 * tests.
 */
public final class SellerRoutes {

  static final String BASE = "/v1/seller";
  static final String PREFIX = BASE + "/";

  private static final Pattern AUTHORITY = Pattern.compile("has(?:Any)?Authority\\(([^)]*)\\)");
  private static final Pattern QUOTED = Pattern.compile("'([^']+)'");
  private static final Pattern STAFF_GUARD =
      Pattern.compile("@sellerAccessGuard\\.allows\\(authentication,\\s*'([^']+)'\\)");

  /** One mapped seller route: its handler, full path and the @PreAuthorize expression (or null). */
  public record Route(Class<?> controller, Method method, String path, String expression) {

    public String describe() {
      return controller.getSimpleName() + "#" + method.getName() + " " + path;
    }

    /** Authority codes named by hasAuthority / hasAnyAuthority in the expression. */
    public Set<String> authorities() {
      Set<String> out = new LinkedHashSet<>();
      if (expression == null) {
        return out;
      }
      Matcher call = AUTHORITY.matcher(expression);
      while (call.find()) {
        Matcher quoted = QUOTED.matcher(call.group(1));
        while (quoted.find()) {
          out.add(quoted.group(1));
        }
      }
      return out;
    }

    /** Seller staff permissions admitted through {@code @sellerAccessGuard.allows} (S-04). */
    public Set<String> staffPermissions() {
      Set<String> out = new LinkedHashSet<>();
      if (expression == null) {
        return out;
      }
      Matcher call = STAFF_GUARD.matcher(expression);
      while (call.find()) {
        out.add(call.group(1));
      }
      return out;
    }
  }

  private SellerRoutes() {}

  public static List<Route> all() {
    ClassPathScanningCandidateComponentProvider scanner =
        new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
    List<Route> routes = new ArrayList<>();
    for (BeanDefinition candidate : scanner.findCandidateComponents("com.kovil")) {
      Class<?> type = ClassUtils.resolveClassName(candidate.getBeanClassName(), null);
      routes.addAll(routesOf(type));
    }
    routes.sort(Comparator.comparing(Route::describe));
    return routes;
  }

  private static List<Route> routesOf(Class<?> type) {
    RequestMapping base = AnnotatedElementUtils.findMergedAnnotation(type, RequestMapping.class);
    String[] prefixes = base == null || base.path().length == 0 ? new String[] {""} : base.path();
    List<Route> out = new ArrayList<>();
    for (Method method : type.getDeclaredMethods()) {
      RequestMapping mapping =
          AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
      if (mapping == null) {
        continue;
      }
      String[] suffixes = mapping.path().length == 0 ? new String[] {""} : mapping.path();
      PreAuthorize guard = AnnotatedElementUtils.findMergedAnnotation(method, PreAuthorize.class);
      for (String prefix : prefixes) {
        for (String suffix : suffixes) {
          String path = prefix + suffix;
          if (path.startsWith(PREFIX) || path.equals(BASE)) {
            out.add(new Route(type, method, path, guard == null ? null : guard.value()));
          }
        }
      }
    }
    return out;
  }
}
