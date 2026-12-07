package com.kovil.ads;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.ads.AdsRepository.CampaignDraft;
import com.kovil.ads.AdsRepository.CampaignRow;
import com.kovil.ads.AdsRepository.CampaignUpdate;
import com.kovil.ads.api.AdsDtos.CampaignPatch;
import com.kovil.ads.api.AdsDtos.CampaignRequest;
import com.kovil.shared.error.ProblemException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AdminAdServiceTest {

  private static final Instant START = Instant.parse("2027-01-01T00:00:00Z");
  private static final Instant END = Instant.parse("2027-02-01T00:00:00Z");

  private final AdsRepository repository = mock(AdsRepository.class);
  private final AdminAdService service =
      new AdminAdService(
          repository, mock(HtmlCreativeValidator.class), mock(BlockCreativeValidator.class));

  private static CampaignRequest request(String pricing, Long bid, Long cap, Long budget) {
    String partner = "CPA".equals(pricing) ? "partner-1" : null;
    return new CampaignRequest(
        "Spring", "STAFF", "staff-1", partner, pricing, bid, cap, budget, "EVEN", START, END);
  }

  private static CampaignRow row(String pricing, String status, long spent) {
    return new CampaignRow(
        UUID.randomUUID(),
        "Spring",
        "STAFF",
        "staff-1",
        "CPA".equals(pricing) ? "partner-1" : null,
        pricing,
        "CPA".equals(pricing) ? 0 : 500,
        3000L,
        10_000L,
        spent,
        "EVEN",
        START,
        END,
        status,
        Instant.parse("2026-12-01T00:00:00Z"));
  }

  private static String detail(Throwable e) {
    return ((ProblemException) e).getBody().getDetail();
  }

  @Test
  void cpaCampaignWithoutBidStoresZeroBid() {
    service.createCampaign(request("CPA", null, 3000L, 10_000L));

    org.mockito.ArgumentCaptor<CampaignDraft> captor =
        org.mockito.ArgumentCaptor.forClass(CampaignDraft.class);
    verify(repository).insertCampaign(captor.capture());
    assertThat(captor.getValue().bidKrw()).isZero();
  }

  @Test
  void fixedCampaignWithoutBidIsRejected() {
    assertThatThrownBy(() -> service.createCampaign(request("FIXED", null, null, 10_000L)))
        .isInstanceOf(ProblemException.class)
        .satisfies(
            e -> assertThat(detail(e)).contains("bid must be positive KRW for CPC and FIXED"));
  }

  @Test
  void cpcBidOfZeroIsRejected() {
    assertThatThrownBy(() -> service.createCampaign(request("CPC", 0L, null, 10_000L)))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void patchMergesOnlyProvidedFields() {
    UUID id = UUID.randomUUID();
    CampaignRow stored = row("CPC", "PAUSED", 0);
    when(repository.findCampaign(id)).thenReturn(Optional.of(stored));

    service.updateCampaign(
        id, new CampaignPatch(null, 700L, null, null, null, null, null, "ACTIVE"));

    verify(repository)
        .updateCampaign(
            eq(id),
            eq(new CampaignUpdate("Spring", 700L, 3000L, 10_000L, "EVEN", START, END, "ACTIVE")));
  }

  @Test
  void patchBudgetBelowSpentIsRejected() {
    UUID id = UUID.randomUUID();
    when(repository.findCampaign(id)).thenReturn(Optional.of(row("CPC", "ACTIVE", 6_000)));

    assertThatThrownBy(
            () ->
                service.updateCampaign(
                    id, new CampaignPatch(null, null, null, 5_000L, null, null, null, null)))
        .isInstanceOf(ProblemException.class)
        .satisfies(e -> assertThat(detail(e)).contains("already spent"));
  }

  @Test
  void endedCampaignCannotBePatched() {
    UUID id = UUID.randomUUID();
    when(repository.findCampaign(id)).thenReturn(Optional.of(row("CPC", "ENDED", 0)));

    assertThatThrownBy(
            () ->
                service.updateCampaign(
                    id, new CampaignPatch("Renamed", null, null, null, null, null, null, null)))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void patchRejectsUnknownStatus() {
    UUID id = UUID.randomUUID();
    when(repository.findCampaign(id)).thenReturn(Optional.of(row("CPC", "ACTIVE", 0)));

    assertThatThrownBy(
            () ->
                service.updateCampaign(
                    id, new CampaignPatch(null, null, null, null, null, null, null, "DRAFT")))
        .isInstanceOf(ProblemException.class)
        .satisfies(e -> assertThat(detail(e)).contains("status must be"));
  }
}
