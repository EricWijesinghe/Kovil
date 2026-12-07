package com.kovil.bundle.internal;

import com.kovil.bundle.api.BundleApi;
import com.kovil.bundle.api.BundleDtos;
import com.kovil.bundle.api.BundleDtos.BundleDetail;
import com.kovil.bundle.api.BundleDtos.BundleDraft;
import com.kovil.bundle.api.BundleDtos.BundleSummary;
import com.kovil.bundle.api.BundleDtos.ComponentDraft;
import com.kovil.bundle.api.BundleDtos.StatusChange;
import com.kovil.bundle.internal.BundleRepository.BundleRow;
import com.kovil.bundle.internal.BundleRepository.ComponentRef;
import com.kovil.bundle.internal.BundleRepository.SkuRow;
import com.kovil.shared.id.Ids;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Bundle commands and queries. Only LIVE bundles are visible to buyers. */
@Service
public class BundleService implements BundleApi {

  private static final int MAX_COMPONENTS = 20;
  private static final int MAX_QTY = 99;
  private static final int MAX_TITLE = 200;
  private static final Set<String> SELLER_STATUSES = Set.of("LIVE", "PAUSED");

  private final BundleRepository repo;

  public BundleService(BundleRepository repo) {
    this.repo = repo;
  }

  @Override
  @Transactional(readOnly = true)
  public List<BundleSummary> liveByNeed(String needSlug) {
    return repo.liveByNeed(needSlug).stream()
        .map(row -> new BundleSummary(row.publicId(), row.title(), row.priceKrw(), units(row.id())))
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public Map<Long, Integer> skuQuantities(UUID bundlePublicId, int bundleQty) {
    if (bundleQty < 1 || bundleQty > MAX_QTY) {
      throw invalid("quantity");
    }
    BundleRow row = liveRow(bundlePublicId);
    Map<Long, Integer> out = new HashMap<>();
    for (ComponentRef ref : repo.componentRefs(row.id())) {
      out.put(ref.skuId(), ref.qty() * bundleQty);
    }
    return out;
  }

  @Transactional(readOnly = true)
  public BundleDetail detail(UUID publicId) {
    return view(liveRow(publicId));
  }

  @Transactional
  public BundleDetail create(long sellerId, BundleDraft draft) {
    validateDraft(draft);
    if (draft.needSlug() != null && !repo.needExists(draft.needSlug())) {
      throw invalid("needSlug");
    }
    long total = componentTotal(sellerId, draft.components());
    if (draft.priceKrw() > total) {
      throw invalid("priceKrw above component total");
    }
    UUID publicId = Ids.newUuidV7();
    long id =
        repo.insertBundle(publicId, sellerId, draft.needSlug(), draft.title(), draft.priceKrw());
    draft.components().forEach(c -> repo.insertComponent(id, resolveSku(c.skuId()).id(), c.qty()));
    return view(ownedRow(sellerId, publicId));
  }

  @Transactional
  public BundleDetail setStatus(long sellerId, UUID publicId, StatusChange change) {
    BundleRow row = ownedRow(sellerId, publicId);
    if (change == null || !SELLER_STATUSES.contains(change.status())) {
      throw invalid("status");
    }
    repo.setStatus(row.id(), change.status());
    return view(ownedRow(sellerId, publicId));
  }

  private int units(long bundleId) {
    return BundleStock.units(repo.stockRows(bundleId));
  }

  private BundleDetail view(BundleRow row) {
    return new BundleDetail(
        row.publicId(),
        row.title(),
        row.priceKrw(),
        row.needSlug(),
        row.status(),
        units(row.id()),
        repo.lines(row.id()));
  }

  private BundleRow liveRow(UUID publicId) {
    return repo.findByPublicId(publicId)
        .filter(r -> BundleDtos.LIVE.equals(r.status()))
        .orElseThrow(BundleService::notFound);
  }

  private BundleRow ownedRow(long sellerId, UUID publicId) {
    return repo.findByPublicId(publicId)
        .filter(r -> r.sellerId() == sellerId)
        .orElseThrow(BundleService::notFound);
  }

  private long componentTotal(long sellerId, List<ComponentDraft> components) {
    long total = 0;
    for (ComponentDraft c : components) {
      SkuRow sku = resolveSku(c.skuId());
      if (sku.sellerId() != sellerId || !"LIVE".equals(sku.productStatus())) {
        throw invalid("component " + c.skuId() + " is not a live product of yours");
      }
      total += sku.priceKrw() * c.qty();
    }
    return total;
  }

  private SkuRow resolveSku(UUID skuId) {
    return repo.sku(skuId).orElseThrow(() -> invalid("component " + skuId + " not found"));
  }

  static void validateDraft(BundleDraft d) {
    if (d == null) {
      throw invalid("body required");
    }
    if (d.title() == null || d.title().isBlank() || d.title().length() > MAX_TITLE) {
      throw invalid("title");
    }
    if (d.priceKrw() <= 0) {
      throw invalid("priceKrw");
    }
    List<ComponentDraft> parts = d.components();
    if (parts == null || parts.isEmpty() || parts.size() > MAX_COMPONENTS) {
      throw invalid("components");
    }
    Set<UUID> seen = new HashSet<>();
    for (ComponentDraft c : parts) {
      if (c.skuId() == null || c.qty() < 1 || c.qty() > MAX_QTY || !seen.add(c.skuId())) {
        throw invalid("components");
      }
    }
  }

  private static ApiException invalid(String detail) {
    return new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, detail);
  }

  private static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not found");
  }
}
