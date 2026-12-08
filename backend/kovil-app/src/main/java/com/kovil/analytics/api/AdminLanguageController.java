package com.kovil.analytics.api;

import static com.kovil.analytics.api.AnalyticsPermissions.FUNNEL_READ;
import static com.kovil.analytics.api.AnalyticsPermissions.I18N_REVIEW_WRITE;

import com.kovil.analytics.api.AnalyticsDtos.NationalityReport;
import com.kovil.analytics.api.AnalyticsDtos.ReviewUploadResult;
import com.kovil.analytics.internal.AnalyticsService;
import com.kovil.analytics.internal.TranslationReviewService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Language expansion console: signup share by nationality and translation review CSV. */
@RestController
@RequestMapping("/v1/admin/analytics")
public class AdminLanguageController {

  private static final String READ = "hasAuthority('" + FUNNEL_READ + "')";
  private static final String REVIEW = "hasAuthority('" + I18N_REVIEW_WRITE + "')";

  private final AnalyticsService analytics;
  private final TranslationReviewService review;

  public AdminLanguageController(AnalyticsService analytics, TranslationReviewService review) {
    this.analytics = analytics;
    this.review = review;
  }

  @GetMapping("/nationality")
  @PreAuthorize(READ)
  public NationalityReport nationality(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return analytics.nationality(from, to);
  }

  @GetMapping("/translation-review/export")
  @PreAuthorize(REVIEW)
  public ResponseEntity<String> exportReview(@RequestParam String locale) {
    // Fixed filename: the locale is never echoed into a response header (CodeQL java/xss).
    String csv = review.exportCsv(locale);
    return ResponseEntity.ok()
        .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=\"pending-translation-review.csv\"")
        .body(csv);
  }

  @PostMapping(value = "/translation-review/upload", consumes = "text/csv")
  @PreAuthorize(REVIEW)
  public ReviewUploadResult uploadReview(@RequestParam String locale, @RequestBody String csv) {
    return review.upload(locale, csv);
  }
}
