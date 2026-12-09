import type { ReturnKind, ReturnReason } from "../api/returns";

/** Evidence photos per claim (C-33); mirrors the API cap. */
export const MAX_CLAIM_PHOTOS = 5;

export type ClaimStep = "product" | "type" | "reason" | "photos" | "outcome";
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
}

export const INITIAL_CLAIM_DRAFT: ReturnDraft = {
  lineId: undefined, kind: "RETURN", reason: undefined, qty: 1, exchangeSkuId: undefined, photoMediaIds: [],
};

/** Size fit and change of mind: buyer pays return shipping. Defect, wrong item and misdescribed items: seller pays. */
export function shippingPayer(reason: ReturnReason): ShippingPayer {
  return reason === "SIZE_MISMATCH" || reason === "CHANGED_MIND" ? "BUYER" : "SELLER";
}

/** Seller-fault claims with a physical defect or wrong item need photo evidence (C-33). */
export function photosRequired(reason: ReturnReason | undefined): boolean {
  return reason === "DEFECTIVE" || reason === "WRONG_ITEM";
}

/** The photo step only appears when the chosen reason needs evidence. */
export function claimSteps(reason: ReturnReason | undefined): ClaimStep[] {
  const base: ClaimStep[] = ["product", "type", "reason"];
  return photosRequired(reason) ? [...base, "photos", "outcome"] : [...base, "outcome"];
}

/** Whether the buyer may leave a step. The photo step needs at least one uploaded READY photo (C-33). */
export function canContinue(step: ClaimStep, draft: ReturnDraft): boolean {
  if (step === "reason") return draft.reason !== undefined;
  if (step === "photos") return draft.photoMediaIds.length > 0;
  return true;
}
