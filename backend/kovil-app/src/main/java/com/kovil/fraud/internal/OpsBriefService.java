package com.kovil.fraud.internal;

import com.kovil.ai.api.PiiRedactor;
import com.kovil.fraud.api.FraudDtos.BriefView;
import com.kovil.shared.web.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owner brief per Seoul day. Built once per day from aggregates, then served from the stored row.
 */
@Service
public class OpsBriefService {

  private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

  private final OpsBriefRepository repo;
  private final BriefModel model;

  public OpsBriefService(OpsBriefRepository repo, BriefModel model) {
    this.repo = repo;
    this.model = model;
  }

  /** Defaults to yesterday (Seoul), the last complete day. */
  @Transactional
  public BriefView brief(LocalDate requested) {
    LocalDate today = LocalDate.now(SEOUL);
    LocalDate day = requested == null ? today.minusDays(1) : requested;
    if (day.isAfter(today)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "day cannot be in the future");
    }
    return repo.brief(day).orElseGet(() -> generate(day));
  }

  private BriefView generate(LocalDate day) {
    KpiSnapshot snapshot = repo.snapshot(day);
    String prompt = PiiRedactor.redact(snapshot.toPrompt());
    BriefModel.Brief brief = model.summarize(snapshot, prompt);
    repo.insert(day, brief.text(), brief.source(), sha256Hex(prompt));
    return repo.brief(day)
        .orElseGet(
            () -> new BriefView(day.toString(), brief.text(), brief.source(), Instant.now()));
  }

  static String sha256Hex(String text) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 unavailable", e);
    }
  }
}
