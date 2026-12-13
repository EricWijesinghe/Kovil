import type { TrustReport } from "../api/trust";

export interface ProductReportGroup {
  targetPublicId: string;
  reportIds: string[];
  firstReportedAt: string;
  reasons: TrustReport["reason"][];
}

/** Open product reports grouped per product (A-07 list: count, first report, distinct reasons), oldest first. */
export function groupOpenProductReports(reports: readonly TrustReport[]): ProductReportGroup[] {
  const groups = new Map<string, ProductReportGroup>();
  for (const r of reports) {
    if (r.subjectType !== "PRODUCT" || r.status !== "OPEN") continue;
    const g = groups.get(r.targetPublicId);
    groups.set(
      r.targetPublicId,
      g === undefined
        ? {
            targetPublicId: r.targetPublicId,
            reportIds: [r.id],
            firstReportedAt: r.createdAt,
            reasons: [r.reason],
          }
        : {
            ...g,
            reportIds: [...g.reportIds, r.id],
            firstReportedAt: r.createdAt < g.firstReportedAt ? r.createdAt : g.firstReportedAt,
            reasons: g.reasons.includes(r.reason) ? g.reasons : [...g.reasons, r.reason],
          },
    );
  }
  return [...groups.values()].sort((a, b) => a.firstReportedAt.localeCompare(b.firstReportedAt));
}

export const openUserReports = (reports: readonly TrustReport[]): TrustReport[] =>
  reports.filter((r) => r.subjectType === "USER" && r.status === "OPEN");
