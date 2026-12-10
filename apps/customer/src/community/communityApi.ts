import { apiRequest } from "../api/client";

export type PostKind = "OOTD" | "QUESTION";
export type QuestionTopic = "SIZE" | "STYLING" | "SKIN_TYPE" | "OTHER";
/** Report codes the server accepts; the label is looked up by code in the reporter's language. */
export type ReportReason = "SPAM" | "ABUSE" | "NUDITY" | "FAKE" | "STOLEN_PHOTO";

export interface ProductTag {
  productId: string;
  title: string;
  priceKrw: number;
}
export interface CommunityPost {
  id: string;
  kind: PostKind;
  topic: QuestionTopic | null;
  authorName: string;
  body: string;
  /** Author language when the body was machine-translated for the viewer, otherwise null. */
  translatedFrom: string | null;
  /** The author's text when body is a translation; null otherwise. */
  originalBody: string | null;
  photoUrl: string | null;
  products: ProductTag[];
  likeCount: number;
  commentCount: number;
  likedByMe: boolean;
  savedByMe: boolean;
  mine: boolean;
  /** ISO 3166 code of the author, shown before the name; null when unknown. */
  authorCountry: string | null;
  /** Operator-picked post, shown with the PICK tag. */
  picked: boolean;
  createdAt: string;
}
export interface CommentView { id: string; authorName: string; body: string; mine: boolean; createdAt: string; translatedFrom: string | null }
export interface CursorPage<T> { items: T[]; nextCursor: string | null }
/** A confirmed purchase the member can tag; tagging one earns the OOTD reward. */
export interface PurchasedProduct { productId: string; title: string; priceKrw: number; deliveredAt: string }
export interface CreatedPost { id: string; pointsEarned: number }
export interface CreatedComment { id: string; pointsEarned: number; pointsToday: number; dailyCapPoints: number }
export interface NewPost { kind: PostKind; topic?: QuestionTopic | null; body: string; photoMediaId: string | null; productIds: string[]; lang?: string }

const auth = (token: string) => ({ token });
const postPath = (id: string) => `/v1/community/posts/${encodeURIComponent(id)}`;

/** Query string from the given pairs; empty values are left out. */
const query = (pairs: Record<string, string | null | undefined>) => {
  const params = new URLSearchParams();
  for (const [k, v] of Object.entries(pairs)) if (v) params.set(k, v);
  const qs = params.toString();
  return qs ? `?${qs}` : "";
};

/** OOTD posts tagged with a product, for the product detail page. Guests pass a null token. `lang` is the reader's language for translation. */
export const listProductOotd = (productId: string, token: string | null, lang?: string, cursor?: string | null) =>
  apiRequest<CursorPage<CommunityPost>>(`/v1/community/products/${encodeURIComponent(productId)}/ootd${query({ lang, cursor })}`, { token: token ?? undefined });

/** Guests pass a null token: the feed is public, writes are not. `lang` is the reader's language for translation. */
export const listPosts = (
  token: string | null,
  kind: PostKind,
  cursor?: string | null,
  topic?: QuestionTopic | null,
  lang?: string,
) =>
  apiRequest<CursorPage<CommunityPost>>(`/v1/community/posts${query({ kind, topic, cursor, lang })}`, {
    token: token ?? undefined,
  });

/** The caller's own posts, including hidden ones so moderation is visible. */
export const listMyPosts = (token: string, cursor?: string | null, kind?: PostKind | null) =>
  apiRequest<CursorPage<CommunityPost>>(`/v1/community/posts/mine${query({ kind, cursor })}`, { token });

export const getPost = (token: string | null, id: string, lang?: string) =>
  apiRequest<CommunityPost>(`${postPath(id)}${query({ lang })}`, { token: token ?? undefined });
export const listComments = (token: string | null, id: string, lang?: string) =>
  apiRequest<CursorPage<CommentView>>(`${postPath(id)}/comments${query({ lang })}`, {
    token: token ?? undefined,
  });
export const createPost = (token: string, body: NewPost) =>
  apiRequest<CreatedPost>("/v1/community/posts", { method: "POST", body, ...auth(token) });
/** Verified purchases, newest first. The server decides what earns points; this only lists them. */
export const listTagCandidates = (token: string) =>
  apiRequest<PurchasedProduct[]>("/v1/community/tag-candidates", { token });
export const editPost = (token: string, id: string, body: string) =>
  apiRequest<void>(postPath(id), { method: "PATCH", body: { body }, ...auth(token) });
export const deletePost = (token: string, id: string) =>
  apiRequest<void>(postPath(id), { method: "DELETE", ...auth(token) });
export const addComment = (token: string, id: string, body: string, lang?: string) =>
  apiRequest<CreatedComment>(`${postPath(id)}/comments`, { method: "POST", body: { body, lang }, ...auth(token) });
export const setLiked = (token: string, id: string, liked: boolean) =>
  apiRequest<void>(`${postPath(id)}/like`, { method: liked ? "PUT" : "DELETE", ...auth(token) });
export const setSaved = (token: string, id: string, saved: boolean) =>
  apiRequest<void>(`${postPath(id)}/save`, { method: saved ? "PUT" : "DELETE", ...auth(token) });
export const reportPost = (token: string, id: string, reason: ReportReason) =>
  apiRequest<void>(`${postPath(id)}/reports`, { method: "POST", body: { reason }, ...auth(token) });
export const setAuthorBlocked = (token: string, id: string, blocked: boolean) =>
  apiRequest<void>(`${postPath(id)}/author-block`, { method: blocked ? "PUT" : "DELETE", ...auth(token) });
