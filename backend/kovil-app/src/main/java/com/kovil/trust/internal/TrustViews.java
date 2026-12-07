package com.kovil.trust.internal;

import com.kovil.trust.api.TrustDtos.ReportStatus;
import com.kovil.trust.api.TrustDtos.ReportView;
import com.kovil.trust.api.TrustDtos.SanctionView;
import com.kovil.trust.api.TrustDtos.TakedownStatus;
import com.kovil.trust.api.TrustDtos.TakedownView;
import com.kovil.trust.internal.TrustReportRepository.ReportRow;
import com.kovil.trust.internal.TrustSanctionRepository.SanctionRow;
import com.kovil.trust.internal.TrustTakedownRepository.TakedownRow;
import java.time.Instant;

/** Maps rows to API views. Internal keys never leave the module. */
final class TrustViews {

  private TrustViews() {}

  static ReportView report(ReportRow row, ReportStatus status) {
    return new ReportView(
        row.id(), row.subjectType(), row.targetPublicId(), row.reason(), status, row.createdAt());
  }

  static SanctionView sanction(SanctionRow row, String status) {
    return new SanctionView(
        row.id(),
        row.subjectType(),
        row.targetPublicId(),
        row.kind(),
        status,
        row.startsAt(),
        row.expiresAt());
  }

  static TakedownView takedown(TakedownRow row, TakedownStatus status, Instant restoreAfter) {
    return new TakedownView(
        row.id(), row.productPublicId(), status, row.rightsBasis(), row.createdAt(), restoreAfter);
  }
}
