package com.kovil.ads;

import com.kovil.ads.AdsRepository.CampaignDraft;
import com.kovil.ads.AdsRepository.CampaignRow;
import com.kovil.ads.AdsRepository.CampaignUpdate;
import com.kovil.ads.AdsRepository.CreativeDraft;
import com.kovil.ads.api.AdsDtos.CampaignPatch;
import com.kovil.ads.api.AdsDtos.CampaignRequest;
import com.kovil.ads.api.AdsDtos.CampaignView;
import com.kovil.ads.api.AdsDtos.CreativeRequest;
import com.kovil.ads.api.AdsDtos.FlightRequest;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.id.Ids;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Staff operations on campaigns, flights and creatives. Every write is validated before it lands.
 */
@Service
public class AdminAdService {

  static final String VALIDATION_FAILED = "VALIDATION_FAILED";
  private static final Set<String> OWNER_TYPES = Set.of("STAFF", "SELLER", "PARTNER");
  private static final Set<String> PACING = Set.of("EVEN", "ASAP");
  static final Set<String> STATUSES = Set.of("ACTIVE", "PAUSED", "ENDED");
  private static final int MAX_NAME = 120;
  private static final int MAX_WEIGHT = 1000;
  private static final String VARIANT_PATTERN = "^[A-Za-z0-9_-]{1,16}$";
  private static final String LOCALE_PATTERN = "^[a-z]{2}(-[A-Za-z]{2,4})?$";

  private final AdsRepository repository;
  private final HtmlCreativeValidator htmlValidator;
  private final BlockCreativeValidator blockValidator;

  public AdminAdService(
      AdsRepository repository,
      HtmlCreativeValidator htmlValidator,
      BlockCreativeValidator blockValidator) {
    this.repository = repository;
    this.htmlValidator = htmlValidator;
    this.blockValidator = blockValidator;
  }

  @Transactional
  public UUID createCampaign(CampaignRequest r) {
    AdPricingModel model = parsePricing(r.pricingModel());
    List<String> errors = campaignErrors(r, model);
    failIfAny(errors);
    UUID id = Ids.newUuidV7();
    repository.insertCampaign(
        new CampaignDraft(
            id,
            r.name().strip(),
            r.ownerType(),
            r.ownerId(),
            r.partnerId(),
            model,
            storedBid(r.bidKrw()),
            r.cpaCapKrw(),
            r.budgetKrw(),
            r.pacing() == null ? "EVEN" : r.pacing(),
            r.startAt(),
            r.endAt()));
    return id;
  }

  @Transactional
  public void setStatus(UUID campaignId, String status) {
    String next = requireStatus(status);
    CampaignRow campaign = requireCampaign(campaignId);
    requireNotEnded(campaign);
    repository.updateStatus(campaignId, next);
  }

  /** Partial update. Pricing model and owner are fixed at creation. Returns the stored campaign. */
  @Transactional
  public CampaignView updateCampaign(UUID campaignId, CampaignPatch p) {
    CampaignRow row = requireCampaign(campaignId);
    requireNotEnded(row);
    String status = p.status() == null ? row.status() : requireStatus(p.status());
    CampaignRequest merged = mergePatch(row, p);
    failIfAny(patchErrors(merged, AdPricingModel.valueOf(row.pricingModel()), row.spentKrw()));
    repository.updateCampaign(
        campaignId,
        new CampaignUpdate(
            merged.name().strip(),
            storedBid(merged.bidKrw()),
            merged.cpaCapKrw(),
            merged.budgetKrw(),
            merged.pacing(),
            merged.startAt(),
            merged.endAt(),
            status));
    return toView(requireCampaign(campaignId));
  }

  /** Staff view of a stored campaign. */
  public static CampaignView toView(CampaignRow r) {
    return new CampaignView(
        r.id(),
        r.name(),
        r.ownerType(),
        r.ownerId(),
        r.partnerId(),
        r.pricingModel(),
        r.bidKrw(),
        r.cpaCapKrw(),
        r.budgetKrw(),
        r.spentKrw(),
        r.pacing(),
        r.startAt(),
        r.endAt(),
        r.status());
  }

  @Transactional
  public UUID addFlight(UUID campaignId, FlightRequest r) {
    CampaignRow campaign = requireCampaign(campaignId);
    AdPlacement placement = parsePlacement(r.placement());
    List<String> locales = r.locales() == null ? List.of() : r.locales();
    int weight = r.weight() == null ? 1 : r.weight();
    failIfAny(flightErrors(campaign, placement, locales, weight));
    UUID id = Ids.newUuidV7();
    repository.insertFlight(id, campaignId, placement, locales, weight);
    return id;
  }

  /** Creates a REVIEW creative. Payload is checked against the allowlist before storage. */
  @Transactional
  public UUID createCreative(UUID campaignId, CreativeRequest r, long actorId) {
    requireCampaign(campaignId);
    String variant = r.variant() == null ? "A" : r.variant();
    failIfAny(creativeFormatErrors(r, variant));
    String payload = payloadFor(r);
    UUID id = Ids.newUuidV7();
    repository.insertCreative(
        new CreativeDraft(id, campaignId, r.kind(), variant, r.locale(), payload, actorId));
    return id;
  }

  @Transactional
  public void decideCreative(UUID creativeId, boolean approve) {
    boolean changed = repository.decideCreative(creativeId, approve ? "APPROVED" : "REJECTED");
    if (!changed) {
      throw new ProblemException(
          HttpStatus.CONFLICT, "ILLEGAL_TRANSITION", "creative is not awaiting review");
    }
  }

  private static String requireStatus(String status) {
    if (!STATUSES.contains(status)) {
      throw invalid("status must be ACTIVE, PAUSED or ENDED");
    }
    return status;
  }

  private static void requireNotEnded(CampaignRow campaign) {
    if ("ENDED".equals(campaign.status())) {
      throw new ProblemException(HttpStatus.CONFLICT, "ILLEGAL_TRANSITION", "campaign has ended");
    }
  }

  /** CPA stores no bid as 0. The payout falls back to the cap alone. */
  private static long storedBid(Long bidKrw) {
    return bidKrw == null ? 0L : bidKrw;
  }

  private static CampaignRequest mergePatch(CampaignRow row, CampaignPatch p) {
    return new CampaignRequest(
        p.name() == null ? row.name() : p.name(),
        row.ownerType(),
        row.ownerId(),
        row.partnerId(),
        row.pricingModel(),
        p.bidKrw() == null ? row.bidKrw() : p.bidKrw(),
        p.cpaCapKrw() == null ? row.cpaCapKrw() : p.cpaCapKrw(),
        p.budgetKrw() == null ? row.budgetKrw() : p.budgetKrw(),
        p.pacing() == null ? row.pacing() : p.pacing(),
        p.startAt() == null ? row.startAt() : p.startAt(),
        p.endAt() == null ? row.endAt() : p.endAt());
  }

  private static List<String> patchErrors(
      CampaignRequest merged, AdPricingModel model, long spent) {
    ArrayList<String> out = new ArrayList<>(campaignErrors(merged, model));
    if (merged.budgetKrw() < spent) {
      out.add("budget cannot be below the amount already spent");
    }
    return out;
  }

  private CampaignRow requireCampaign(UUID id) {
    return repository
        .findCampaign(id)
        .orElseThrow(() -> ProblemException.notFound("campaign not found"));
  }

  private static List<String> campaignErrors(CampaignRequest r, AdPricingModel model) {
    ArrayList<String> out = new ArrayList<>();
    if (r.name() == null || r.name().isBlank() || r.name().strip().length() > MAX_NAME) {
      out.add("name must be 1-" + MAX_NAME + " characters");
    }
    if (!OWNER_TYPES.contains(r.ownerType()) || r.ownerId() == null || r.ownerId().isBlank()) {
      out.add("owner type and id are required");
    }
    if (r.budgetKrw() <= 0) {
      out.add("budget must be positive KRW");
    }
    out.addAll(bidErrors(r.bidKrw(), model));
    if (model == AdPricingModel.CPA && (r.partnerId() == null || r.cpaCapKrw() == null)) {
      out.add("CPA campaigns need partner_id and cpa_cap_krw");
    }
    if (r.cpaCapKrw() != null && r.cpaCapKrw() <= 0) {
      out.add("cpa cap must be positive");
    }
    if (r.pacing() != null && !PACING.contains(r.pacing())) {
      out.add("pacing must be EVEN or ASAP");
    }
    if (r.startAt() == null || r.endAt() == null || !r.endAt().isAfter(r.startAt())) {
      out.add("end must be after start");
    }
    return out;
  }

  /**
   * CPC (max per click) and FIXED (price per impression) need a bid. CPA takes no bid, or 0 for
   * none, because the payout is the cap.
   */
  private static List<String> bidErrors(Long bidKrw, AdPricingModel model) {
    if (model == AdPricingModel.CPA) {
      return bidKrw == null || bidKrw >= 0 ? List.of() : List.of("cpa bid cannot be negative");
    }
    return bidKrw == null || bidKrw <= 0
        ? List.of("bid must be positive KRW for CPC and FIXED")
        : List.of();
  }

  /**
   * Auctioned placements take CPC campaigns. Fixed slots take FIXED, or CPA for partner landings.
   */
  private static List<String> flightErrors(
      CampaignRow campaign, AdPlacement placement, List<String> locales, int weight) {
    ArrayList<String> out = new ArrayList<>();
    String model = campaign.pricingModel();
    if (placement.auctioned() && !"CPC".equals(model)) {
      out.add("auctioned placement needs a CPC campaign");
    }
    if (!placement.auctioned() && "CPC".equals(model)) {
      out.add("fixed placement cannot take a CPC campaign");
    }
    if (weight < 1 || weight > MAX_WEIGHT) {
      out.add("weight must be 1-" + MAX_WEIGHT);
    }
    for (String locale : locales) {
      if (!locale.matches(LOCALE_PATTERN)) {
        out.add("invalid locale: " + locale);
      }
    }
    return out;
  }

  private static List<String> creativeFormatErrors(CreativeRequest r, String variant) {
    ArrayList<String> out = new ArrayList<>();
    if (!variant.matches(VARIANT_PATTERN)) {
      out.add("variant must be 1-16 letters, digits, _ or -");
    }
    if (r.locale() != null && !r.locale().matches(LOCALE_PATTERN)) {
      out.add("invalid locale");
    }
    if (!"BLOCK".equals(r.kind()) && !"HTML".equals(r.kind())) {
      out.add("kind must be BLOCK or HTML");
    }
    return out;
  }

  private String payloadFor(CreativeRequest r) {
    if ("HTML".equals(r.kind())) {
      failIfAny(htmlValidator.violations(r.html()));
      return json(Map.of("html", r.html()));
    }
    failIfAny(blockValidator.violations(r.headline(), r.cta(), r.imageUrl(), r.ctaUrl()));
    return json(
        Map.of(
            "headline", r.headline(),
            "cta", r.cta(),
            "imageUrl", r.imageUrl(),
            "ctaUrl", r.ctaUrl()));
  }

  private static String json(Map<String, String> fields) {
    return JsonMapper.shared().writeValueAsString(fields);
  }

  static AdPricingModel parsePricing(String raw) {
    try {
      return AdPricingModel.valueOf(raw == null ? "" : raw.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw invalid("pricing model must be CPC, FIXED or CPA");
    }
  }

  static AdPlacement parsePlacement(String raw) {
    try {
      return AdPlacement.valueOf(raw == null ? "" : raw.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw invalid("unknown placement");
    }
  }

  private static void failIfAny(List<String> errors) {
    if (!errors.isEmpty()) {
      throw invalid(String.join("; ", errors));
    }
  }

  private static ProblemException invalid(String detail) {
    return new ProblemException(HttpStatus.BAD_REQUEST, VALIDATION_FAILED, detail);
  }
}
