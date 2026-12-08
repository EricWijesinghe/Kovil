package com.kovil.promo.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

/** RBAC guard: stop needs promo:manage, the review queue needs promo:read or manage. */
class PromoAdminControllerRbacTest {

  @Test
  void stopRequiresManageAuthority() throws NoSuchMethodException {
    Method stop =
        PromoAdminController.class.getDeclaredMethod("stop", Authentication.class, UUID.class);

    String expression = stop.getAnnotation(PreAuthorize.class).value();

    assertThat(expression)
        .contains(PromoPermissions.PROMO_MANAGE)
        .doesNotContain(PromoPermissions.PROMO_READ);
  }

  @Test
  void sellerReviewAllowsReadOrManage() throws NoSuchMethodException {
    Method review = PromoAdminController.class.getDeclaredMethod("sellerReview");

    String expression = review.getAnnotation(PreAuthorize.class).value();

    assertThat(expression)
        .contains(PromoPermissions.PROMO_READ)
        .contains(PromoPermissions.PROMO_MANAGE);
  }
}
