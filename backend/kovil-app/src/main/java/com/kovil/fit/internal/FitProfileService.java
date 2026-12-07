package com.kovil.fit.internal;

import com.kovil.fit.api.FitDtos.FitProfileRequest;
import com.kovil.fit.api.FitDtos.FitProfileView;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Owner-scoped fit profile. Body metrics are sealed on write and opened only for the owner. */
@Service
public class FitProfileService {

  private static final FitProfileView EMPTY = new FitProfileView(false, null, null, null, Map.of());

  private final FitRepository repository;
  private final FitCrypto crypto;

  FitProfileService(FitRepository repository, FitCrypto crypto) {
    this.repository = repository;
    this.crypto = crypto;
  }

  public FitProfileView get(long userId) {
    return repository
        .findProfile(userId)
        .map(p -> view(p, repository.findUsualSizes(userId)))
        .orElse(EMPTY);
  }

  @Transactional
  public FitProfileView save(long userId, FitProfileRequest request) {
    boolean optIn = request.bodyOptIn();
    repository.upsertProfile(
        userId,
        optIn,
        optIn ? crypto.seal(request.heightCm()) : null,
        optIn ? crypto.seal(request.weightKg()) : null,
        request.bodyShape());
    repository.deleteUsualSizes(userId);
    Map<String, String> sizes = request.usualSizes() == null ? Map.of() : request.usualSizes();
    for (Map.Entry<String, String> entry : sizes.entrySet()) {
      if (repository.insertUsualSize(userId, entry.getKey(), entry.getValue()) == 0) {
        throw FitErrors.invalid("usualSizes: unknown category " + entry.getKey());
      }
    }
    return get(userId);
  }

  @Transactional
  public void delete(long userId) {
    repository.deleteUsualSizes(userId);
    repository.deleteProfile(userId);
  }

  private FitProfileView view(FitProfileRow row, List<UsualSizeRow> sizes) {
    Map<String, String> bySlug = new LinkedHashMap<>();
    sizes.forEach(s -> bySlug.put(s.slug(), s.size()));
    return new FitProfileView(
        row.bodyOptIn(),
        row.bodyOptIn() ? crypto.open(row.heightEnc()) : null,
        row.bodyOptIn() ? crypto.open(row.weightEnc()) : null,
        row.bodyShape(),
        bySlug);
  }
}
