package com.kovil.ads;

import com.kovil.ads.AdsRepository.CampaignRow;
import com.kovil.ads.api.AdsDtos.CampaignPatch;
import com.kovil.ads.api.AdsDtos.CampaignRequest;
import com.kovil.ads.api.AdsDtos.CampaignView;
import com.kovil.ads.api.AdsDtos.CreativeRequest;
import com.kovil.ads.api.AdsDtos.CreativeView;
import com.kovil.ads.api.AdsDtos.FlightRequest;
import com.kovil.ads.api.AdsDtos.SellerCampaignPatch;
import com.kovil.ads.api.AdsDtos.SellerCampaignRequest;
import com.kovil.ads.api.AdsDtos.VariantResult;
import com.kovil.shared.error.ProblemException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seller self-serve campaigns. Every read and write is limited to campaigns the caller owns; a
 * foreign id answers NOT_FOUND. Delegates validation and storage to the staff services.
 */
@Service
public class SellerAdService {

  static final String OWNER_TYPE = "SELLER";
  static final String PLACEMENT = "SELLER_PROMOTION";
  private static final String PRICING = "CPC";
  private static final String BLOCK = "BLOCK";
  private static final int LIST_LIMIT = 100;

  private final AdsRepository repository;
  private final AdminAdService admin;
  private final AdminAdQueryService queries;

  public SellerAdService(
      AdsRepository repository, AdminAdService admin, AdminAdQueryService queries) {
    this.repository = repository;
    this.admin = admin;
    this.queries = queries;
  }

  @Transactional(readOnly = true)
  public List<CampaignView> list(long sellerId) {
    return repository.listSellerCampaigns(String.valueOf(sellerId), LIST_LIMIT).stream()
        .map(AdminAdService::toView)
        .toList();
  }

  /** Creates a CPC campaign and its seller promotion flight in one transaction. */
  @Transactional
  public UUID create(long sellerId, SellerCampaignRequest r) {
    UUID id =
        admin.createCampaign(
            new CampaignRequest(
                r.name(),
                OWNER_TYPE,
                String.valueOf(sellerId),
                null,
                PRICING,
                r.bidKrw(),
                null,
                r.budgetKrw(),
                null,
                r.startAt(),
                r.endAt()));
    admin.addFlight(id, new FlightRequest(PLACEMENT, List.of(), 1));
    return id;
  }

  /** Bid, budget, name, and pause or resume. Other fields are not seller-editable. */
  @Transactional
  public CampaignView update(long sellerId, UUID id, SellerCampaignPatch p) {
    owned(sellerId, id);
    String status = p.status();
    if (status != null && !"ACTIVE".equals(status) && !"PAUSED".equals(status)) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST,
          AdminAdService.VALIDATION_FAILED,
          "status must be ACTIVE or PAUSED");
    }
    return admin.updateCampaign(
        id, new CampaignPatch(p.name(), p.bidKrw(), null, p.budgetKrw(), null, null, null, status));
  }

  @Transactional(readOnly = true)
  public List<CreativeView> creatives(long sellerId, UUID id) {
    owned(sellerId, id);
    return queries.creatives(id);
  }

  /** Seller creatives are BLOCK only and land in REVIEW, same as staff-created ones. */
  @Transactional
  public UUID createCreative(long sellerId, UUID id, CreativeRequest body) {
    owned(sellerId, id);
    if (!BLOCK.equals(body.kind())) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, AdminAdService.VALIDATION_FAILED, "kind must be BLOCK");
    }
    return admin.createCreative(id, body, sellerId);
  }

  @Transactional(readOnly = true)
  public List<VariantResult> stats(long sellerId, UUID id) {
    owned(sellerId, id);
    return queries.variantResults(id);
  }

  private CampaignRow owned(long sellerId, UUID id) {
    return repository
        .findSellerCampaign(String.valueOf(sellerId), id)
        .orElseThrow(() -> ProblemException.notFound("campaign not found"));
  }
}
