package com.kovil.fit.internal;

import com.kovil.fit.api.FitDtos.SizeRecommendationView;
import com.kovil.fit.internal.SizeRecommender.FitCounts;
import com.kovil.fit.internal.SizeRecommender.Result;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Personal size pick for a LIVE product. Reads the caller's own profile only. */
@Service
public class SizeRecommendationService {

  private final FitRepository repository;
  private final FitCrypto crypto;

  SizeRecommendationService(FitRepository repository, FitCrypto crypto) {
    this.repository = repository;
    this.crypto = crypto;
  }

  public SizeRecommendationView recommend(long userId, UUID productPublicId) {
    ProductRef product =
        repository.findLiveProduct(productPublicId).orElseThrow(FitErrors::productNotFound);
    List<String> sizes = repository.chartSizes(product.id());
    String usual = repository.findUsualSize(userId, product.categoryId()).orElse(null);
    Result result = SizeRecommender.recommend(sizes, usual, similarBuyers(userId, product.id()));
    return new SizeRecommendationView(
        result.size(), result.confidencePercent(), result.sampleSize(), result.basis());
  }

  /** Similar-buyer signal only exists when the caller opted in with both metrics. */
  private FitCounts similarBuyers(long userId, long productId) {
    return repository
        .findProfile(userId)
        .filter(p -> p.bodyOptIn() && p.heightEnc() != null && p.weightEnc() != null)
        .map(
            p ->
                repository.similarBuyerFits(
                    productId, crypto.open(p.heightEnc()), crypto.open(p.weightEnc())))
        .orElse(FitCounts.NONE);
  }
}
