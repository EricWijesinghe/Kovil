import type { KycSummary } from "../api/ops";

/** SellerKyc document statuses meaning "nothing uploaded" (backend com.kovil.seller.internal.SellerKyc). */
const MISSING = new Set(["NOT_PROVIDED", "NOT_STARTED"]);

/** Prototype "서류 2/3": documents provided out of the KYC document list. */
export const docsProvided = (kyc: KycSummary): { done: number; total: number } => ({
  done: kyc.documents.filter((d) => !MISSING.has(d.status)).length,
  total: kyc.documents.length,
});

export const docTone = (status: string): "green" | "amber" | "red" | "gray" =>
  status === "VERIFIED" || status === "APPROVED"
    ? "green"
    : status === "REJECTED"
      ? "red"
      : MISSING.has(status)
        ? "gray"
        : "amber";
