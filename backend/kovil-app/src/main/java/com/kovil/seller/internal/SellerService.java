package com.kovil.seller.internal;

import static com.kovil.seller.internal.SellerApplicationStatus.APPROVED;
import static com.kovil.seller.internal.SellerApplicationStatus.REJECTED;
import static com.kovil.seller.internal.SellerApplicationStatus.REQUESTED;
import static com.kovil.seller.internal.SellerApplicationStatus.VERIFYING;

import com.kovil.seller.api.SellerApi;
import com.kovil.seller.api.SellerApproved;
import com.kovil.seller.api.SellerDtos.AdminApplicationView;
import com.kovil.seller.api.SellerDtos.AdminSellerItem;
import com.kovil.seller.api.SellerDtos.AdminSellerKyc;
import com.kovil.seller.api.SellerDtos.ApplicationDraft;
import com.kovil.seller.api.SellerDtos.ApplicationView;
import com.kovil.seller.api.SellerDtos.KycHistoryEntry;
import com.kovil.seller.api.SellerDtos.KycSummary;
import com.kovil.seller.api.SellerDtos.ProfileView;
import com.kovil.seller.api.SellerDtos.SellerQualityMetrics;
import com.kovil.seller.api.SellerDtos.WarningEntry;
import com.kovil.seller.api.SellerIdentityView;
import com.kovil.seller.api.SellerRequestSubmitted;
import com.kovil.seller.api.SellerReturnTerms;
import com.kovil.shared.id.Ids;
import com.kovil.shared.time.DispatchDeadline;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.CursorPage;
import com.kovil.trust.api.TrustStatus;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Seller grant lifecycle and seller identity reads. Publishes SellerApproved through Modulith. */
@Service
public class SellerService implements SellerApi {

  private static final Duration QUALITY_WINDOW = Duration.ofDays(30);
  private static final int WARNING_HISTORY_LIMIT = 20;

  private static final String MASK = "******";
  private static final int MAX_REASON = 500;
  private static final int HISTORY_LIMIT = 50;

  private final SellerRepository repo;
  private final SellerCrypto crypto;
  private final ApplicationEventPublisher events;
  private final TrustStatus trust;
  private final StoreSettingsRepository store;

  public SellerService(
      SellerRepository repo,
      SellerCrypto crypto,
      ApplicationEventPublisher events,
      TrustStatus trust,
      StoreSettingsRepository store) {
    this.repo = repo;
    this.crypto = crypto;
    this.events = events;
    this.trust = trust;
    this.store = store;
  }

  @Override
  public boolean isApprovedSeller(long userId) {
    return repo.profileExistsForUser(userId);
  }

  @Override
  public Optional<String> shopNameOf(long userId) {
    return repo.findProfileByUser(userId).map(ProfileRow::shopName);
  }

  @Override
  public Optional<SellerReturnTerms> returnTermsOf(long userId) {
    return store.find(userId).map(s -> new SellerReturnTerms(s.returnAddress(), s.returnFeeKrw()));
  }

  @Override
  public Optional<SellerIdentityView> identityOf(long userId) {
    return repo.findProfileByUser(userId).map(this::identityView);
  }

  @Transactional
  public ApplicationView apply(long userId, ApplicationDraft draft) {
    SellerDraftValidator.validate(draft);
    if (repo.profileExistsForUser(userId)) {
      throw SellerErrors.conflict(SellerErrors.ALREADY_SELLER, "Seller profile exists");
    }
    if (repo.findOpenByUser(userId).isPresent()) {
      throw SellerErrors.conflict(SellerErrors.APPLICATION_OPEN, "Application already open");
    }
    try {
      repo.insertApplication(seal(userId, draft));
    } catch (DuplicateKeyException race) {
      throw SellerErrors.conflict(SellerErrors.APPLICATION_OPEN, "Application already open");
    }
    ApplicationView view =
        repo.findLatestByUser(userId).map(SellerService::applicationView).orElseThrow();
    events.publishEvent(new SellerRequestSubmitted(view.id(), userId));
    return view;
  }

  @Transactional(readOnly = true)
  public ApplicationView myApplication(long userId) {
    return repo.findLatestByUser(userId)
        .map(SellerService::applicationView)
        .orElseThrow(SellerErrors::notFound);
  }

  @Transactional(readOnly = true)
  public ProfileView profile(long userId) {
    return repo.findProfileByUser(userId)
        .map(this::profileView)
        .orElseThrow(SellerErrors::forbidden);
  }

  @Transactional
  public ApplicationView approve(UUID publicId, long reviewerId) {
    ApplicationRow app = lock(publicId);
    SellerApplicationStatus decided = decide(app.status(), APPROVED);
    SellerFields f = app.fields();
    if (repo.profileExistsForUser(f.userId()) || repo.profileExistsForRegNo(f.regNoBidx())) {
      throw SellerErrors.conflict(SellerErrors.SELLER_EXISTS, "Seller already registered");
    }
    repo.insertProfile(f, f.displayName());
    repo.updateApplicationStatus(app.id(), decided, reviewerId, null);
    events.publishEvent(new SellerApproved(app.publicId(), f.userId()));
    return new ApplicationView(
        app.publicId(), decided.name(), null, app.submittedAt(), Instant.now());
  }

  /** Rejection needs a non-blank reason of at most MAX_REASON characters (400 otherwise). */
  static String requireReason(String rawReason) {
    String reason = rawReason == null ? "" : rawReason.strip();
    if (reason.isEmpty() || reason.length() > MAX_REASON) {
      throw SellerErrors.invalid("reason");
    }
    return reason;
  }

  @Transactional
  public ApplicationView reject(UUID publicId, long reviewerId, String rawReason) {
    String reason = requireReason(rawReason);
    ApplicationRow app = lock(publicId);
    SellerApplicationStatus decided = decide(app.status(), REJECTED);
    repo.updateApplicationStatus(app.id(), decided, reviewerId, reason);
    return new ApplicationView(
        app.publicId(), decided.name(), reason, app.submittedAt(), Instant.now());
  }

  @Transactional(readOnly = true)
  public CursorPage<AdminApplicationView> openApplications(String cursor, int limit) {
    List<ApplicationRow> rows = repo.pageOpenApplications(afterId(cursor), limit + 1);
    CursorPage<ApplicationRow> page = CursorPage.of(rows, limit, r -> String.valueOf(r.id()));
    return new CursorPage<>(
        page.items().stream().map(this::adminApplicationView).toList(), page.nextCursor());
  }

  @Transactional(readOnly = true)
  public AdminSellerKyc sellerKyc(UUID publicId) {
    ProfileRow p = repo.findProfileByPublicId(publicId).orElseThrow(SellerErrors::notFound);
    KycSummary kyc =
        SellerKyc.summary(
            p.tier(),
            p.kycStatus(),
            "VERIFIED",
            crypto.open(p.regNoEnc()),
            p.salesRegNoEnc() == null ? null : crypto.open(p.salesRegNoEnc()));
    List<KycHistoryEntry> history =
        repo.applicationsByUser(p.userId(), HISTORY_LIMIT).stream()
            .map(
                r ->
                    new KycHistoryEntry(
                        r.status().name(), r.reviewNote(), r.submittedAt(), r.updatedAt()))
            .toList();
    UUID userPublicId = repo.userPublicId(p.userId()).orElseThrow(SellerErrors::notFound);
    String contact = crypto.open(p.identity().contact());
    return new AdminSellerKyc(p.publicId(), p.shopName(), kyc, history, userPublicId, contact);
  }

  /** Quality metrics over the last 30 days plus the penalty ledger (A-04). */
  @Transactional(readOnly = true)
  public SellerQualityMetrics qualityMetrics(UUID publicId) {
    ProfileRow p = repo.findProfileByPublicId(publicId).orElseThrow(SellerErrors::notFound);
    Instant since = Instant.now().minus(QUALITY_WINDOW);
    SellerRepository.QualityCounts counts = repo.qualityCounts(p.userId(), since);
    SellerRepository.ResponseTotals responses = repo.responseTotals(p.userId(), since);
    Instant now = Instant.now();
    long late =
        repo.dispatchRows(p.userId(), since).stream()
            .filter(
                d ->
                    SellerPenaltyPolicy.lateDispatch(
                        DispatchDeadline.of(d.paidAt()), d.shippedAt(), now))
            .count();
    List<WarningEntry> warnings =
        repo.recentWarnings(p.userId(), WARNING_HISTORY_LIMIT).stream()
            .map(w -> new WarningEntry(w.kind(), w.createdAt()))
            .toList();
    return new SellerQualityMetrics(
        SellerPenaltyPolicy.ratePercent(counts.soldOutCancels(), counts.orders()),
        SellerPenaltyPolicy.SOLD_OUT_PERCENT_LIMIT,
        counts.soldOutCancels(),
        counts.orders(),
        SellerPenaltyPolicy.ratePercent(counts.claims(), counts.orders()),
        counts.claims(),
        SellerPenaltyPolicy.averageResponseHours(responses.totalSeconds(), responses.replies()),
        counts.openOrders(),
        late,
        repo.warningCount(p.userId()),
        SellerPenaltyPolicy.WARNINGS_BEFORE_EXPOSURE_BLOCK,
        latestExposureBlock(p.userId()),
        warnings);
  }

  /** Later of the automatic warning-ledger block and a manual trust EXPOSURE_BLOCK. */
  private Instant latestExposureBlock(long userId) {
    return Stream.of(repo.exposureBlockedUntil(userId), trust.exposureBlockedUntil(userId))
        .flatMap(Optional::stream)
        .max(Instant::compareTo)
        .orElse(null);
  }

  private AdminApplicationView adminApplicationView(ApplicationRow r) {
    SellerFields f = r.fields();
    KycSummary kyc =
        SellerKyc.summary(
            SellerKyc.APPLICANT_LEVEL,
            "NONE",
            SellerKyc.bizDocStatus(r.status()),
            crypto.open(f.regNoEnc()),
            f.salesRegNoEnc() == null ? null : crypto.open(f.salesRegNoEnc()));
    return new AdminApplicationView(
        r.publicId(), r.status().name(), r.reviewNote(), r.submittedAt(), r.updatedAt(), kyc);
  }

  @Transactional(readOnly = true)
  public CursorPage<AdminSellerItem> sellers(String cursor, int limit) {
    List<ProfileRow> rows = repo.pageProfiles(afterId(cursor), limit + 1);
    CursorPage<ProfileRow> page = CursorPage.of(rows, limit, r -> String.valueOf(r.userId()));
    return new CursorPage<>(
        page.items().stream()
            .map(r -> new AdminSellerItem(r.publicId(), r.shopName(), r.kycStatus(), r.createdAt()))
            .toList(),
        page.nextCursor());
  }

  private ApplicationRow lock(UUID publicId) {
    return repo.lockByPublicId(publicId).orElseThrow(SellerErrors::notFound);
  }

  /** REQUESTED passes through VERIFYING on the way to a decision; every other step is guarded. */
  static SellerApplicationStatus decide(
      SellerApplicationStatus current, SellerApplicationStatus decision) {
    SellerApplicationStatus verifying =
        current == REQUESTED ? REQUESTED.moveTo(VERIFYING) : current;
    return verifying.moveTo(decision);
  }

  private static long afterId(String cursor) {
    String raw = CursorCodec.decode(cursor);
    if (raw == null) {
      return 0L;
    }
    try {
      return Long.parseLong(raw);
    } catch (NumberFormatException ex) {
      throw SellerErrors.invalid("cursor");
    }
  }

  private SellerFields seal(long userId, ApplicationDraft d) {
    String regNo = d.regNo();
    String sales = d.salesRegNo() == null || d.salesRegNo().isBlank() ? null : d.salesRegNo();
    SealedIdentity identity =
        new SealedIdentity(
            crypto.seal(d.representative()),
            crypto.seal(d.contact()),
            crypto.seal(d.address().road()),
            crypto.seal(d.address().detail()),
            crypto.seal(d.address().postalCode()));
    return new SellerFields(
        Ids.newUuidV7(),
        userId,
        d.displayName(),
        d.businessType(),
        crypto.seal(regNo),
        crypto.regNoBlindIndex(regNo),
        crypto.seal(sales),
        identity);
  }

  private SellerIdentityView identityView(ProfileRow p) {
    String regNo = crypto.open(p.regNoEnc());
    String sales = p.salesRegNoEnc() == null ? "" : crypto.open(p.salesRegNoEnc());
    return new SellerIdentityView(
        p.shopName(),
        crypto.open(p.identity().representative()),
        sales,
        mask(regNo),
        crypto.open(p.identity().contact()),
        address(p.identity()));
  }

  private String address(SealedIdentity identity) {
    String road = crypto.open(identity.road());
    String detail = crypto.open(identity.detail());
    return Stream.of(road, detail)
        .filter(Objects::nonNull)
        .filter(v -> !v.isBlank())
        .collect(Collectors.joining(" "));
  }

  private ProfileView profileView(ProfileRow p) {
    String sales = p.salesRegNoEnc() == null ? null : mask(crypto.open(p.salesRegNoEnc()));
    return new ProfileView(
        p.shopName(),
        p.businessType(),
        mask(crypto.open(p.regNoEnc())),
        sales,
        p.kycStatus(),
        p.tier(),
        p.payoutStatus());
  }

  /** Last four characters only, per contract (businessNoMasked). */
  static String mask(String value) {
    return MASK + value.substring(Math.max(0, value.length() - 4));
  }

  private static ApplicationView applicationView(ApplicationRow r) {
    return new ApplicationView(
        r.publicId(), r.status().name(), r.reviewNote(), r.submittedAt(), r.updatedAt());
  }
}
