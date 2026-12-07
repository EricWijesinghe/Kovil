package com.kovil;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import java.lang.annotation.Annotation;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

class ArchitectureTest {

  private static final List<String> MODULES =
      List.of(
          "auth",
          "user",
          "seller",
          "catalog",
          "order",
          "payment",
          "settlement",
          "audit",
          "system",
          "shared");
  private static final JavaClasses CLASSES = new ClassFileImporter().importPackages("com.kovil");

  @Test
  void otherModulesReachInternalPackagesNever() {
    for (String module : MODULES) {
      ArchRule rule =
          noClasses()
              .that()
              .resideOutsideOfPackage("com.kovil." + module + "..")
              .should()
              .dependOnClassesThat()
              .resideInAPackage("com.kovil." + module + ".internal..");
      rule.check(CLASSES);
    }
  }

  @Test
  void controllersLiveInApiPackages() {
    for (Class<? extends Annotation> controller : List.of(Controller.class, RestController.class)) {
      ArchRule rule =
          classes()
              .that()
              .areAnnotatedWith(controller)
              .should()
              .resideInAPackage("..api..")
              .allowEmptyShould(true);
      rule.check(CLASSES);
    }
  }
}
