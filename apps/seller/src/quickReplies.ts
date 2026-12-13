import { sellerRequest } from "./api";
import type { SellerSession } from "./session";

/** Mirrors chat/api/QuickReplyDtos. The store keeps at most 20 replies of up to 500 characters. */
export interface QuickReply {
  readonly id: string;
  readonly body: string;
  readonly createdAt: string;
}

export const QUICK_REPLY_MAX = 20;
export const QUICK_REPLY_MAX_LENGTH = 500;
const CHIP_LABEL_LENGTH = 14;

export const listQuickReplies = (session: SellerSession): Promise<readonly QuickReply[]> =>
  sellerRequest<readonly QuickReply[]>(session, "/v1/seller/quick-replies");

export const addQuickReply = (session: SellerSession, body: string): Promise<QuickReply> =>
  sellerRequest<QuickReply>(session, "/v1/seller/quick-replies", { method: "POST", body: { body: body.trim() } });

export const deleteQuickReply = (session: SellerSession, id: string): Promise<void> =>
  sellerRequest<void>(session, `/v1/seller/quick-replies/${encodeURIComponent(id)}`, { method: "DELETE" });

/** Chip text: the first line, cut to a short label with an ellipsis (prototype chips are 4-8 words). */
export function chipLabel(body: string): string {
  const firstLine = body.trim().split("\n")[0] ?? "";
  return firstLine.length > CHIP_LABEL_LENGTH ? `${firstLine.slice(0, CHIP_LABEL_LENGTH)}…` : firstLine;
}

/** Inserting a reply appends it to what the seller already typed, on a new line. */
export function insertReply(draft: string, body: string): string {
  const trimmed = draft.trimEnd();
  return trimmed === "" ? body : `${trimmed}\n${body}`;
}

export type NewReplyError = "empty" | "tooLong" | "full";

export function newReplyError(body: string, count: number): NewReplyError | null {
  const text = body.trim();
  if (text === "") return "empty";
  if (text.length > QUICK_REPLY_MAX_LENGTH) return "tooLong";
  if (count >= QUICK_REPLY_MAX) return "full";
  return null;
}
