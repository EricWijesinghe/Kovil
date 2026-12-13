import type { ApplicationStatus, SellerApplicationDocument } from "../../api/sellerMoney";
import type { SellerDocType } from "../wizard/sellerDocuments";

/** Onboarding slots the applicant can upload, in the order the status screen shows them. */
export const DOCUMENT_SLOTS: readonly SellerDocType[] = ["BUSINESS_REG", "SALES_REG", "BANK_BOOK"];

/** Slots listed only once a file exists (the bank-book copy is not yet asked for by every onboarding flow). */
const SHOWN_WHEN_UPLOADED: readonly SellerDocType[] = ["BANK_BOOK"];

export type SlotState = "UPLOADED" | "REJECTED" | "MISSING";

export interface DocumentSlot {
  docType: SellerDocType;
  state: SlotState;
  /** The reviewer's reason, shown as one red line next to the slot. Only set when REJECTED. */
  reason: string | null;
  /** A rejected slot gets "다시 올리기" while the application is still open or was rejected. */
  canReupload: boolean;
}

interface ApplicationLike {
  status: ApplicationStatus;
  documents?: readonly SellerApplicationDocument[] | undefined;
}

/** Per-slot review state for the S-02 rejected-application screen. */
export function documentSlots(app: ApplicationLike): DocumentSlot[] {
  const reuploadable = app.status !== "APPROVED";
  const present = (docType: SellerDocType) => app.documents?.some((d) => d.docType === docType) ?? false;
  return DOCUMENT_SLOTS.filter((docType) => !SHOWN_WHEN_UPLOADED.includes(docType) || present(docType)).map((docType) => {
    const doc = app.documents?.find((d) => d.docType === docType);
    if (!doc) return { docType, state: "MISSING" as const, reason: null, canReupload: false };
    const rejected = doc.status === "REJECTED";
    return {
      docType,
      state: rejected ? "REJECTED" : "UPLOADED",
      reason: rejected ? doc.reason : null,
      canReupload: rejected && reuploadable,
    };
  });
}

/** The slot list appears on a rejected application, or as soon as any document is rejected. */
export function showsDocumentSlots(app: ApplicationLike): boolean {
  return app.status === "REJECTED" || (app.documents ?? []).some((d) => d.status === "REJECTED");
}

/** Reapplying is allowed once nothing is still rejected (the server refuses with DOCUMENT_REJECTED otherwise). */
export function canReapply(app: ApplicationLike): boolean {
  return app.status === "REJECTED" && !(app.documents ?? []).some((d) => d.status === "REJECTED");
}
