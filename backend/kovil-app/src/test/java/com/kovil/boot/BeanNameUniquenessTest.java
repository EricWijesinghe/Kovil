package com.kovil.boot;

import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.beans.Introspector;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

/**
 * Two beans with one name fail the context at boot (Spring Boot 4 leaves bean overriding off). This
 * mirrors the default naming rules on production sources, so the failure shows before any context.
 */
class BeanNameUniquenessTest {

  private static final List<Class<? extends Annotation>> STEREOTYPES =
      List.of(
          Component.class,
          Service.class,
          Repository.class,
          Controller.class,
          RestController.class,
          Configuration.class);

  private static final JavaClasses MAIN =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          .importPackages("com.kovil");

  @Test
  void everyBeanNameIsOwnedByExactlyOneDefinition() {
    Map<String, List<String>> owners = new TreeMap<>();
    for (JavaClass type : MAIN) {
      if (isStereotype(type)) {
        owners.computeIfAbsent(classBeanName(type), k -> new ArrayList<>()).add(type.getName());
      }
      for (JavaMethod method : type.getMethods()) {
        if (method.isAnnotatedWith(Bean.class)) {
          // @Bean names default to the method name; no @Bean(name=...) exists in the codebase.
          owners
              .computeIfAbsent(method.getName(), k -> new ArrayList<>())
              .add(type.getName() + "#" + method.getName());
        }
      }
    }

    assertThat(owners).as("bean names found").isNotEmpty();
    List<String> duplicates =
        owners.entrySet().stream()
            .filter(e -> e.getValue().size() > 1)
            .map(e -> e.getKey() + " -> " + e.getValue())
            .collect(Collectors.toList());
    assertThat(duplicates).as("duplicate bean names").isEmpty();
  }

  private static boolean isStereotype(JavaClass type) {
    return STEREOTYPES.stream().anyMatch(type::isAnnotatedWith);
  }

  /** Spring's name: an explicit stereotype value wins, else the short class name, decapitalized. */
  private static String classBeanName(JavaClass type) {
    Class<?> reflected = type.reflect();
    for (Class<? extends Annotation> stereotype : STEREOTYPES) {
      Annotation annotation = reflected.getAnnotation(stereotype);
      if (annotation != null && !explicitValue(annotation).isBlank()) {
        return explicitValue(annotation);
      }
    }
    String shortName = type.getName().substring(type.getPackageName().length() + 1);
    return Introspector.decapitalize(shortName.replace('$', '.'));
  }

  private static String explicitValue(Annotation annotation) {
    try {
      return (String) annotation.annotationType().getMethod("value").invoke(annotation);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }
}
