package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InboxDealLinkTest {

  private static final UUID PRODUCT = UUID.fromString("0190c0de-1111-7222-8333-444455556666");

  @Test
  void dealLinkCarriesProductAndRateInsideOneToNinetyNine() {
    String link = InboxDealLink.forDeal(PRODUCT.toString(), "20");

    assertThat(link).isEqualTo("/product/" + PRODUCT + "?discount=20");
    assertThat(InboxDealLink.productId(link)).isEqualTo(Optional.of(PRODUCT));
    assertThat(InboxDealLink.discount(link)).isEqualTo(20);
  }

  @Test
  void rateOutOfRangeIsLeftOutOfTheLink() {
    assertThat(InboxDealLink.forDeal(PRODUCT.toString(), "0")).isEqualTo("/product/" + PRODUCT);
    assertThat(InboxDealLink.forDeal(PRODUCT.toString(), "100")).isEqualTo("/product/" + PRODUCT);
    assertThat(InboxDealLink.forDeal(PRODUCT.toString(), "abc")).isEqualTo("/product/" + PRODUCT);
  }

  @Test
  void plainProductLinkHasNoRateAndOtherLinksAreIgnored() {
    assertThat(InboxDealLink.discount("/product/" + PRODUCT)).isNull();
    assertThat(InboxDealLink.productId("/orders/123")).isEmpty();
    assertThat(InboxDealLink.productId("/product/not-a-uuid")).isEmpty();
    assertThat(InboxDealLink.discount(null)).isNull();
  }
}
