package com.kovil.sellerassist.internal;

import com.kovil.ai.api.PiiRedactor;
import com.kovil.sellerassist.api.SellerAssistDtos.ListingDraft;
import com.kovil.sellerassist.api.SellerAssistDtos.ListingDraftRequest;
import com.kovil.sellerassist.api.SellerAssistDtos.PolicyFlag;
import com.kovil.sellerassist.internal.CategoryRules.CategorySuggestion;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.system.api.FeatureFlags;
import com.kovil.system.api.FlagSubject;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Orchestrates one draft: flag gate, validation, redaction, composition, policy screen. */
@Service
public class ListingDraftService {

  static final String FLAG_KEY = "ai.seller_assist";
  private static final int MAX_TEXT = 200;
  private static final int MAX_PHOTOS = 10;

  private final FeatureFlags featureFlags;
  private final AiDraftWriter drafts;

  public ListingDraftService(FeatureFlags featureFlags, AiDraftWriter drafts) {
    this.featureFlags = featureFlags;
    this.drafts = drafts;
  }

  public ListingDraft draft(Actor actor, ListingDraftRequest request) {
    requireEnabled(actor);
    ListingDraftRequest clean = redact(validate(request));
    String text = searchable(clean);
    CategorySuggestion category = CategoryRules.suggest(text);
    List<PolicyFlag> flags = PolicyScanner.scan(text);
    return new ListingDraft(
        drafts.compose(clean),
        category.code(),
        category.sizeChartTemplate(),
        flags,
        flags.isEmpty());
  }

  private void requireEnabled(Actor actor) {
    Set<String> roles =
        actor.roles().stream().map(Role::name).collect(Collectors.toUnmodifiableSet());
    FlagSubject subject = new FlagSubject(String.valueOf(actor.userId()), roles, null);
    if (!featureFlags.isEnabled(FLAG_KEY, subject)) {
      throw new ApiException(
          HttpStatus.NOT_FOUND, ErrorCode.FEATURE_DISABLED, "Seller assistant is not enabled");
    }
  }

  static ListingDraftRequest validate(ListingDraftRequest request) {
    if (request == null || request.productName() == null || request.productName().isBlank()) {
      throw invalid("productName");
    }
    for (String value :
        List.of(
            request.productName(),
            nullToEmpty(request.brand()),
            nullToEmpty(request.material()),
            nullToEmpty(request.color()),
            nullToEmpty(request.size()),
            nullToEmpty(request.condition()))) {
      if (value.length() > MAX_TEXT) {
        throw invalid("field length");
      }
    }
    List<String> photos = request.photoAltTexts() == null ? List.of() : request.photoAltTexts();
    if (photos.size() > MAX_PHOTOS
        || photos.stream().anyMatch(p -> p != null && p.length() > MAX_TEXT)) {
      throw invalid("photoAltTexts");
    }
    return request;
  }

  private static ListingDraftRequest redact(ListingDraftRequest request) {
    List<String> photos = request.photoAltTexts() == null ? List.of() : request.photoAltTexts();
    return new ListingDraftRequest(
        PiiRedactor.redact(request.productName()),
        PiiRedactor.redact(request.brand()),
        PiiRedactor.redact(request.material()),
        PiiRedactor.redact(request.color()),
        PiiRedactor.redact(request.size()),
        PiiRedactor.redact(request.condition()),
        photos.stream().map(p -> PiiRedactor.redact(nullToEmpty(p))).toList());
  }

  private static String searchable(ListingDraftRequest request) {
    return String.join(
        " ",
        nullToEmpty(request.productName()),
        nullToEmpty(request.brand()),
        nullToEmpty(request.material()),
        nullToEmpty(request.color()),
        nullToEmpty(request.size()),
        nullToEmpty(request.condition()),
        String.join(" ", request.photoAltTexts()));
  }

  private static ApiException invalid(String field) {
    return new ApiException(
        HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "Invalid " + field);
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
