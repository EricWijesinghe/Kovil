package com.kovil.support.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.support.api.SupportCategory;
import com.kovil.support.api.SupportSource;
import com.kovil.support.api.SupportStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class SupportPolicyTest {

  private static final Instant NOW = Instant.parse("2027-03-01T03:00:00Z");
  private static final String PREFIX = "support/42/";

  @Test
  void customerReplyReopensWaitingAndResolvedTickets() {
    assertThat(SupportPolicy.afterCustomerReply(SupportStatus.WAITING_CUSTOMER))
        .isEqualTo(SupportStatus.IN_PROGRESS);
    assertThat(SupportPolicy.afterCustomerReply(SupportStatus.RESOLVED))
        .isEqualTo(SupportStatus.IN_PROGRESS);
    assertThat(SupportPolicy.afterCustomerReply(SupportStatus.OPEN)).isEqualTo(SupportStatus.OPEN);
  }

  @Test
  void closedTicketsTakeNoReplies() {
    assertThatThrownBy(() -> SupportPolicy.afterCustomerReply(SupportStatus.CLOSED))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.code()).isEqualTo("ILLEGAL_TRANSITION"));
    assertThatThrownBy(() -> SupportPolicy.afterStaffReply(SupportStatus.CLOSED))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void staffReplyHandsBackToCustomer() {
    assertThat(SupportPolicy.afterStaffReply(SupportStatus.IN_PROGRESS))
        .isEqualTo(SupportStatus.WAITING_CUSTOMER);
  }

  @Test
  void staffCannotSetOpenOrReopenClosed() {
    assertThatThrownBy(
            () -> SupportPolicy.requireStaffTarget(SupportStatus.IN_PROGRESS, SupportStatus.OPEN))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(
            () -> SupportPolicy.requireStaffTarget(SupportStatus.CLOSED, SupportStatus.IN_PROGRESS))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.code()).isEqualTo("ILLEGAL_TRANSITION"));
    SupportPolicy.requireStaffTarget(SupportStatus.RESOLVED, SupportStatus.CLOSED);
  }

  @Test
  void resolvedAtKeepsFirstTimeAndClearsOnReopen() {
    Instant first = NOW.minus(Duration.ofHours(1));
    assertThat(SupportPolicy.resolvedAt(SupportStatus.RESOLVED, first, NOW)).isEqualTo(first);
    assertThat(SupportPolicy.resolvedAt(SupportStatus.CLOSED, null, NOW)).isEqualTo(NOW);
    assertThat(SupportPolicy.resolvedAt(SupportStatus.IN_PROGRESS, first, NOW)).isNull();
  }

  @Test
  void attachmentKeysMustStayUnderOwnPrefix() {
    assertThat(SupportPolicy.validKeys(List.of(PREFIX + "a.jpg"), PREFIX)).hasSize(1);
    assertThat(SupportPolicy.validKeys(null, PREFIX)).isEmpty();
    assertInvalid(List.of("support/7/a.jpg"), PREFIX);
    assertInvalid(List.of(PREFIX + "../b.jpg"), PREFIX);
    assertInvalid(List.of("returns/1/a.jpg"), SupportPolicy.KEY_PREFIX);
    assertInvalid(List.of(PREFIX + "a b.jpg"), PREFIX);
    assertInvalid(
        List.of(
            PREFIX + "x.jpg",
            PREFIX + "x.jpg",
            PREFIX + "x.jpg",
            PREFIX + "x.jpg",
            PREFIX + "x.jpg",
            PREFIX + "x.jpg"),
        PREFIX);
  }

  @Test
  void urgentCategoriesGetShortTargets() {
    SupportSla urgent = SupportSla.forCategory(SupportCategory.PAYMENT);
    SupportSla standard = SupportSla.forCategory(SupportCategory.OTHER);

    assertThat(urgent.firstResponseDue(NOW)).isEqualTo(NOW.plus(Duration.ofHours(4)));
    assertThat(standard.resolutionDue(NOW)).isEqualTo(NOW.plus(Duration.ofHours(120)));
  }

  private static void assertInvalid(List<String> keys, String prefix) {
    assertThatThrownBy(() -> SupportPolicy.validKeys(keys, prefix))
        .isInstanceOfSatisfying(
            ApiException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED));
  }

  @Test
  void sellerNoResponseNeedsAnOrderThatIsNotConfirmedYet() {
    SupportPolicy.checkSellerNoResponse(
        SupportCategory.SELLER_NO_RESPONSE, SupportSource.ORDER, "PAID");
    SupportPolicy.checkSellerNoResponse(SupportCategory.ORDER, SupportSource.GENERAL, null);

    assertThatThrownBy(
            () ->
                SupportPolicy.checkSellerNoResponse(
                    SupportCategory.SELLER_NO_RESPONSE, SupportSource.GENERAL, null))
        .isInstanceOf(ApiException.class);
    assertThatThrownBy(
            () ->
                SupportPolicy.checkSellerNoResponse(
                    SupportCategory.SELLER_NO_RESPONSE, SupportSource.ORDER, "PURCHASE_CONFIRMED"))
        .isInstanceOf(ApiException.class);
  }

  @Test
  void sellerNoResponseIsUrgentLikeOtherOrderIssues() {
    assertThat(SupportSla.forCategory(SupportCategory.SELLER_NO_RESPONSE))
        .isEqualTo(SupportSla.URGENT);
  }
}
