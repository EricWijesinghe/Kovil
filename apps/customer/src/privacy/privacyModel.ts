import type { ConsentStatus, DeletionBlockers, DocumentStatus } from "./privacyApi";

/** True when deleting the account would forfeit any points or coupons. */
export function hasLoss(b: DeletionBlockers): boolean {
  return b.pointsBalance > 0 || b.couponCount > 0;
}

/** Ids the server needs in an acceptance call: every required document at its current version. */
export function requiredDocumentIds(status: ConsentStatus): string[] {
  return status.documents.filter((d) => d.required).map((d) => d.documentId);
}

/** Required documents the user has not accepted yet, i.e. the re-consent prompt content. */
export function pendingRequired(status: ConsentStatus): DocumentStatus[] {
  return status.documents.filter((d) => d.required && !d.accepted);
}

/** Terms and privacy have full-text pages on the web; other kinds (MARKETING) have none. */
export function webPageFor(kind: string): "terms" | "privacy" | null {
  if (kind === "TERMS") return "terms";
  if (kind === "PRIVACY_POLICY") return "privacy";
  return null;
}
