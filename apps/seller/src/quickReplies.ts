import { sellerRequest } from "./api";
import type { QuickReply } from "./quickReplyRules";
import type { SellerSession } from "./session";

export type { QuickReply } from "./quickReplyRules";
export { QUICK_REPLY_MAX, QUICK_REPLY_MAX_LENGTH, chipLabel, insertReply, newReplyError } from "./quickReplyRules";

export const listQuickReplies = (session: SellerSession): Promise<readonly QuickReply[]> =>
  sellerRequest<readonly QuickReply[]>(session, "/v1/seller/quick-replies");

export const addQuickReply = (session: SellerSession, body: string): Promise<QuickReply> =>
  sellerRequest<QuickReply>(session, "/v1/seller/quick-replies", { method: "POST", body: { body: body.trim() } });

export const deleteQuickReply = (session: SellerSession, id: string): Promise<void> =>
  sellerRequest<void>(session, `/v1/seller/quick-replies/${encodeURIComponent(id)}`, { method: "DELETE" });
