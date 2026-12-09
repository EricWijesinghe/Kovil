import type { ReturnKind, ReturnReason } from "../api/returns";

/** Evidence photos per claim (C-33); mirrors the API cap. */
export const MAX_CLAIM_PHOTOS = 5;
/** Mirrors RefundCalculator.RETURN_SHIPPING_FEE_KRW; the server quote is the amount actually charged. */
export const RETURN_SHIPPING_FEE_KRW = 6000;
/** Buyer-facing options on the type step; HELP opens the seller chat and files no claim. */
export const CLAIM_TYPES: readonly (ReturnKind | "HELP")[] = ["RETURN", "EXCHANGE", "HELP"];

export type ClaimStep = "product" | "type" | "reason" | "photos" | "resolution" | "outcome";
export type ShippingPayer = "BUYER" | "SELLER";

export interface ReturnDraft {
  lineId: string | undefined;
  kind: ReturnKind;
  /** Chosen by the buyer on the reason step; no default so a claim is never filed by accident. */
  reason: ReturnReason | undefined;
  qty: number;
  exchangeSkuId: string | undefined;
  /** RETURN media ids of the evidence photos (C-33); required for defect and wrong item. */
  photoMediaIds: string[];
  /** Optional "Tell us more" text from the photo step (proto c-claim-4). */
  reasonNote: string;
}

export const INITIAL_CLAIM_DRAFT: ReturnDraft = {
  lineId: undefined, kind: "RETURN", reason: undefined, qty: 1, exchangeSkuId: undefined, photoMediaIds: [], reasonNote: "",
};

/** Size fit and change of mind: buyer pays return shipping. Defect, wrong item, misdescribed and late items: seller pays. */
export function shippingPayer(reason: ReturnReason): ShippingPayer {
  return reason === "SIZE_MISMATCH" || reason === "CHANGED_MIND" ? "BUYER" : "SELLER";
}

/** Won amount as shown in the claim copy ("₩6,000"). */
export function won(krw: number): string {
  return `₩${krw.toLocaleString("en-US")}`;
}

/** Seller-fault claims with a physical defect or wrong item need photo evidence (C-33). */
export function photosRequired(reason: ReturnReason | undefined): boolean {
  return reason === "DEFECTIVE" || reason === "WRONG_ITEM";
}

/** Reason, then the photo step only when the reason needs evidence, then resolution (exchange size or refund account), then the summary. */
export function claimSteps(reason: ReturnReason | undefined): ClaimStep[] {
  const base: ClaimStep[] = ["product", "type", "reason"];
  const photos: ClaimStep[] = photosRequired(reason) ? ["photos"] : [];
  return [...base, ...photos, "resolution", "outcome"];
}

/**
 * Whether the buyer may leave a step. The photo step needs at least one uploaded READY photo (C-33).
 * The resolution step is decided by the host (exchange size chosen, or refund account valid).
 */
export function canContinue(step: ClaimStep, draft: ReturnDraft, resolutionReady: boolean): boolean {
  if (step === "reason") return draft.reason !== undefined;
  if (step === "photos") return draft.photoMediaIds.length > 0;
  if (step === "resolution") return resolutionReady;
  return true;
}
