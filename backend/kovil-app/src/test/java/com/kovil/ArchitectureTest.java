package com.kovil;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.kovil.audit.AuditWriter;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import java.lang.annotation.Annotation;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

class ArchitectureTest {

  private static final List<String> MODULES =
      List.of(
          "auth",
          "user",
          "seller",
          "address",
          "catalog",
          "notify",
          "order",
          "payment",
          "settlement",
          "audit",
          "system",
          "rbac",
          "shared",
          "review",
          "qna",
          "returns",
          "shipping",
          "cart",
          "inventory",
          "media",
          "trust",
          "privacy",
          "loyalty",
          "priceprotect",
          "analytics",
          "referral",
          "survey",
          "promo",
          "recent",
          "fit",
          "timedeal",
          "likes",
          "support",
          "telecom",
          "bundle",
          "taxinvoice",
<<<<<<< HEAD
          "chat",
          "translation",
=======
          "community",
>>>>>>> 5a4dd20 (feat: community module OOTD, questions, comments, likes, saves, reports (c3-community-points-my-1))
          "trust");
  private static final JavaClasses CLASSES = new ClassFileImporter().importPackages("com.kovil");

  @Test
  void otherModulesReachInternalPackagesNever() {
    for (String module : MODULES) {
      ArchRule rule =
          noClasses()
              .that()
              .resideOutsideOfPackage("com.kovil." + module + "..")
              // End-to-end money ITs drive several modules on purpose; they are test code only.
              .and()
              .resideOutsideOfPackage("com.kovil.money..")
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

  @Test
  void everyControllerMethodIsAuthorized() {
    ArchRule rule =
        methods()
            .that()
            .areDeclaredInClassesThat()
            .areAnnotatedWith(RestController.class)
            .should()
            .beAnnotatedWith(PreAuthorize.class)
            .allowEmptyShould(true);
    rule.check(CLASSES);
  }

  /** Controllers read the audit log through AuditService; only services append to the chain. */
  @Test
  void controllersNeverWriteAuditLogDirectly() {
    for (Class<? extends Annotation> controller : List.of(Controller.class, RestController.class)) {
      noClasses()
          .that()
          .areAnnotatedWith(controller)
          .should()
          .dependOnClassesThat()
          .areAssignableTo(AuditWriter.class)
          .allowEmptyShould(true)
          .check(CLASSES);
      noClasses()
          .that()
          .areAnnotatedWith(controller)
          .should()
          .dependOnClassesThat()
          .haveSimpleName("AuditRepository")
          .allowEmptyShould(true)
          .check(CLASSES);
    }
  }

  /**
   * ADR-012: only the guarded RoleService (and the system SELLER grant) write role rows. The signup
   * CUSTOMER grant in UserAccounts is the default role, not an elevation, so it is exempt.
   */
  @Test
  void roleRowsAreWrittenOnlyOnTheRoleGrantPath() {
    onlyRoleGrantPathCalls(
            "com.kovil.rbac.RoleRepository",
            "grant",
            "long",
            "com.kovil.shared.security.Role",
            "java.lang.Long")
        .check(CLASSES);
    onlyRoleGrantPathCalls(
            "com.kovil.rbac.RoleRepository", "revoke", "long", "com.kovil.shared.security.Role")
        .check(CLASSES);
    onlyRoleGrantPathCalls(
            "com.kovil.user.internal.UserRepository",
            "grantRole",
            "long",
            "com.kovil.shared.security.Role")
        .check(CLASSES);
  }

  private static ArchRule onlyRoleGrantPathCalls(String owner, String method, String... params) {
    return noClasses()
        .that()
        .doNotHaveFullyQualifiedName("com.kovil.rbac.RoleService")
        .and()
        .doNotHaveFullyQualifiedName("com.kovil.rbac.SellerGrantListener")
        .and()
        .doNotHaveFullyQualifiedName("com.kovil.user.api.UserAccounts")
        .and()
        .haveNameNotMatching(".*Test")
        .should()
        .callMethod(owner, method, params);
  }

  /**
   * Every grant or revoke in RoleService is checked by RoleGuard before the repository is touched.
   */
  @Test
  void roleServiceChecksRoleGuardBeforeWriting() {
    classes()
        .that()
        .haveFullyQualifiedName("com.kovil.rbac.RoleService")
        .should()
        .callMethod(
            "com.kovil.rbac.RoleGuard",
            "check",
            "com.kovil.shared.security.Actor",
            "long",
            "com.kovil.shared.security.Role")
        .check(CLASSES);
  }
}
