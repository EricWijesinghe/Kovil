package com.kovil.ads;

import com.kovil.ads.AdsAdminQueries.CampaignFilter;
import com.kovil.ads.AdsAdminQueries.Keyset;
import com.kovil.ads.AdsRepository.CampaignRow;
import com.kovil.ads.api.AdsDtos.CampaignView;
import com.kovil.ads.api.AdsDtos.CreativeView;
import com.kovil.ads.api.AdsDtos.VariantResult;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.CursorPage;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff read operations on campaigns, creatives and A/B results. */
@Service
public class AdminAdQueryService {

  private static final Set<String> FILTER_STATUSES = Set.of("DRAFT", "ACTIVE", "PAUSED", "ENDED");
  private static final char SEPARATOR = '|';

  private final AdsRepository repository;
  private final AdsAdminQueries queries;

  public AdminAdQueryService(AdsRepository repository, AdsAdminQueries queries) {
    this.repository = repository;
    this.queries = queries;
  }

  /** Newest first. Cursor is the keyset of the last row on the previous page. */
  @Transactional(readOnly = true)
  public CursorPage<CampaignView> campaigns(
      String status, String placement, String partner, String cursor, int limit) {
    if (status != null && !FILTER_STATUSES.contains(status)) {
      throw invalid("status must be DRAFT, ACTIVE, PAUSED or ENDED");
    }
    String placementName =
        placement == null ? null : AdminAdService.parsePlacement(placement).name();
    CampaignFilter filter = new CampaignFilter(status, placementName, blankToNull(partner));
    List<CampaignRow> rows = queries.listCampaigns(filter, decodeKeyset(cursor), limit + 1);
    CursorPage<CampaignRow> page =
        CursorPage.of(rows, limit, r -> encodeKeyset(r.createdAt(), r.id()));
    return new CursorPage<>(
        page.items().stream().map(AdminAdService::toView).toList(), page.nextCursor());
  }

  @Transactional(readOnly = true)
  public List<CreativeView> creatives(UUID campaignId) {
    requireCampaign(campaignId);
    return queries.listCreatives(campaignId);
  }

  @Transactional(readOnly = true)
  public List<VariantResult> variantResults(UUID campaignId) {
    requireCampaign(campaignId);
    return queries.variantFunnel(campaignId);
  }

  private void requireCampaign(UUID id) {
    repository.findCampaign(id).orElseThrow(() -> ProblemException.notFound("campaign not found"));
  }

  /** Cursor position uses created_at, which is what the list is ordered by. */
  static String encodeKeyset(Instant createdAt, UUID id) {
    return CursorCodec.encode(createdAt + String.valueOf(SEPARATOR) + id);
  }

  static Keyset decodeKeyset(String cursor) {
    String raw = CursorCodec.decode(cursor);
    if (raw == null) {
      return null;
    }
    int at = raw.lastIndexOf(SEPARATOR);
    try {
      return new Keyset(
          Instant.parse(raw.substring(0, at)), UUID.fromString(raw.substring(at + 1)));
    } catch (IllegalArgumentException | StringIndexOutOfBoundsException ex) {
      throw invalid("cursor is not valid");
    }
  }

  private static String blankToNull(String s) {
    return s == null || s.isBlank() ? null : s.strip();
  }

  private static ProblemException invalid(String detail) {
    return new ProblemException(HttpStatus.BAD_REQUEST, AdminAdService.VALIDATION_FAILED, detail);
  }
}
