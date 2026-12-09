import type { OpenTicketRequest, SupportCategory, SupportSource, SupportStatus } from "./supportApi";

export const CATEGORIES: readonly SupportCategory[] = [
  "ORDER", "DELIVERY", "RETURN_EXCHANGE", "PAYMENT", "PRODUCT", "ACCOUNT", "OTHER",
];

/** Picked from an order's help entry only; the server rejects it without an ORDER source. */
export const ORDER_ONLY_CATEGORIES: readonly SupportCategory[] = ["SELLER_NO_RESPONSE"];

export const SUBJECT_MAX = 200;
export const BODY_MAX = 4000;

export interface TicketDraft {
  source: SupportSource;
  category: SupportCategory;
  subject: string;
  body: string;
  orderId?: string | undefined;
  productId?: string | undefined;
}

/** Error keys (support.error.*) for a draft. Empty array means the draft can be sent. */
export function draftErrors(draft: TicketDraft): string[] {
  const errors: string[] = [];
  if (draft.subject.trim().length === 0) errors.push("support.error.subjectRequired");
  if (draft.subject.length > SUBJECT_MAX) errors.push("support.error.subjectTooLong");
  if (draft.body.trim().length === 0) errors.push("support.error.bodyRequired");
  if (draft.body.length > BODY_MAX) errors.push("support.error.bodyTooLong");
  if (draft.source === "ORDER" && !draft.orderId) errors.push("support.error.orderRequired");
  if (draft.source === "PRODUCT" && !draft.productId) errors.push("support.error.productRequired");
  if (ORDER_ONLY_CATEGORIES.includes(draft.category) && draft.source !== "ORDER") {
    errors.push("support.error.orderRequired");
  }
  return errors;
}

/** Trims text and drops the reference that does not match the source. */
export function toRequest(draft: TicketDraft): OpenTicketRequest {
  return {
    source: draft.source,
    category: draft.category,
    subject: draft.subject.trim(),
    body: draft.body.trim(),
    ...(draft.source === "ORDER" ? { orderId: draft.orderId } : {}),
    ...(draft.source === "PRODUCT" ? { productId: draft.productId } : {}),
  };
}

/** Open statuses still need the customer's attention or the team's. */
export function isOpenStatus(status: SupportStatus): boolean {
  return status !== "RESOLVED" && status !== "CLOSED";
}

/** i18n key for a status label. */
export function statusKey(status: SupportStatus): string {
  return `support.status.${status}`;
}

/** Whether the customer can still send a reply on this ticket. */
export function canReply(status: SupportStatus): boolean {
  return status !== "CLOSED";
}
