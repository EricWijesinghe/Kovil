package com.kovil.ads;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.ads.AdsRepository.CampaignRow;
import com.kovil.ads.api.AdsDtos.CampaignPatch;
import com.kovil.ads.api.AdsDtos.CampaignRequest;
import com.kovil.ads.api.AdsDtos.CreativeRequest;
import com.kovil.ads.api.AdsDtos.FlightRequest;
import com.kovil.ads.api.AdsDtos.SellerCampaignPatch;
import com.kovil.ads.api.AdsDtos.SellerCampaignRequest;
import com.kovil.shared.error.ProblemException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SellerAdServiceTest {

  private static final Instant START = Instant.parse("2027-01-01T00:00:00Z");
  private static final Instant END = Instant.parse("2027-02-01T00:00:00Z");
  private static final UUID CAMPAIGN = UUID.randomUUID();

  private final AdsRepository repository = mock(AdsRepository.class);
  private final AdminAdService admin = mock(AdminAdService.class);
  private final AdminAdQueryService queries = mock(AdminAdQueryService.class);
  private final SellerAdService service = new SellerAdService(repository, admin, queries);

  private static CampaignRow ownedBy(String ownerId) {
    return new CampaignRow(
        CAMPAIGN, "Spring", "SELLER", ownerId, null, "CPC", 500L, null, 10_000L, 0L, "EVEN", START,
        END, "ACTIVE", START);
  }

  private void ownerIs(String sellerId) {
    when(repository.findSellerCampaign(eq(sellerId), eq(CAMPAIGN)))
        .thenReturn(Optional.of(ownedBy(sellerId)));
  }

  private void foreign(String sellerId) {
    when(repository.findSellerCampaign(eq(sellerId), eq(CAMPAIGN))).thenReturn(Optional.empty());
  }

  private static void assertNotFound(Throwable e) {
    assertThat(e).isInstanceOf(ProblemException.class);
    assertThat(((ProblemException) e).getBody().getDetail()).isEqualTo("campaign not found");
  }

  @Test
  void createsSellerCpcCampaignWithPromotionFlight() {
    when(admin.createCampaign(any())).thenReturn(CAMPAIGN);

    UUID id = service.create(7L, new SellerCampaignRequest("Spring", 500L, 10_000L, START, END));

    ArgumentCaptor<CampaignRequest> captor = ArgumentCaptor.forClass(CampaignRequest.class);
    verify(admin).createCampaign(captor.capture());
    assertThat(captor.getValue().ownerType()).isEqualTo("SELLER");
    assertThat(captor.getValue().ownerId()).isEqualTo("7");
    assertThat(captor.getValue().pricingModel()).isEqualTo("CPC");
    assertThat(captor.getValue().partnerId()).isNull();
    verify(admin).addFlight(CAMPAIGN, new FlightRequest("SELLER_PROMOTION", List.of(), 1));
    assertThat(id).isEqualTo(CAMPAIGN);
  }

  @Test
  void otherSellersGetNotFoundOnEveryCampaignRoute() {
    foreign("8");

    assertThatThrownBy(
            () -> service.update(8L, CAMPAIGN, new SellerCampaignPatch(null, 900L, null, "PAUSED")))
        .satisfies(SellerAdServiceTest::assertNotFound);
    assertThatThrownBy(() -> service.creatives(8L, CAMPAIGN))
        .satisfies(SellerAdServiceTest::assertNotFound);
    assertThatThrownBy(() -> service.stats(8L, CAMPAIGN))
        .satisfies(SellerAdServiceTest::assertNotFound);
    assertThatThrownBy(() -> service.createCreative(8L, CAMPAIGN, blockCreative()))
        .satisfies(SellerAdServiceTest::assertNotFound);

    verify(admin, never()).updateCampaign(any(), any());
    verify(admin, never()).createCreative(any(), any(), anyLong());
    verify(queries, never()).creatives(any());
    verify(queries, never()).variantResults(any());
  }

  @Test
  void ownerPausesAndBidsOnOwnCampaign() {
    ownerIs("7");

    service.update(7L, CAMPAIGN, new SellerCampaignPatch(null, 800L, null, "PAUSED"));

    verify(admin)
        .updateCampaign(
            eq(CAMPAIGN),
            eq(new CampaignPatch(null, 800L, null, null, null, null, null, "PAUSED")));
  }

  @Test
  void sellerCannotEndOrDirectlyStatusOutsideActivePaused() {
    ownerIs("7");

    assertThatThrownBy(
            () -> service.update(7L, CAMPAIGN, new SellerCampaignPatch(null, null, null, "ENDED")))
        .isInstanceOf(ProblemException.class);
    verify(admin, never()).updateCampaign(any(), any());
  }

  @Test
  void sellerCreativesAreBlockOnlyAndGoThroughStaffValidation() {
    ownerIs("7");
    CreativeRequest html =
        new CreativeRequest("HTML", "A", null, null, null, null, null, "<p>x</p>");

    assertThatThrownBy(() -> service.createCreative(7L, CAMPAIGN, html))
        .isInstanceOf(ProblemException.class);
    verify(admin, never()).createCreative(any(), any(), anyLong());

    when(admin.createCreative(eq(CAMPAIGN), any(), eq(7L))).thenReturn(UUID.randomUUID());
    service.createCreative(7L, CAMPAIGN, blockCreative());
    verify(admin).createCreative(eq(CAMPAIGN), eq(blockCreative()), eq(7L));
  }

  private static CreativeRequest blockCreative() {
    return new CreativeRequest(
        "BLOCK",
        "A",
        "ko",
        "Headline",
        "Shop",
        "https://cdn.example/a.png",
        "https://example.com/a",
        null);
  }
}
