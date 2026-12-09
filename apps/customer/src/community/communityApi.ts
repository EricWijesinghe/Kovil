import { apiRequest } from "../api/client";


export type PostKind = "OOTD" | "QUESTION";

export interface ProductTag { productId: string; title: string; priceKrw: number }
export interface CommunityPost {
  id: string;
  kind: PostKind;
  authorName: string;
  body: string;
  photoUrl: string | null;
  products: ProductTag[];
  likeCount: number;
  commentCount: number;
  likedByMe: boolean;
  savedByMe: boolean;
  mine: boolean;
  createdAt: string;
}
export interface CursorPage<T> { items: T[]; nextCursor: string | null }
/** A confirmed purchase the member can tag; tagging one earns the OOTD reward. */
export interface PurchasedProduct { productId: string; title: string; priceKrw: number; deliveredAt: string }
export interface CreatedPost { id: string; pointsEarned: number }
export interface CreatedComment { id: string; pointsEarned: number }

/** Guests pass a null token: the feed is public, writes are not. */
export const listPosts = (token: string | null, kind: PostKind, cursor?: string | null) => {
  const params = new URLSearchParams({ kind });
  if (cursor) params.set("cursor", cursor);
  return apiRequest<CursorPage<CommunityPost>>(`/v1/community/posts?${params.toString()}`, { token: token ?? undefined });
};

/** The caller's own posts, including hidden ones so moderation is visible. */
export const listMyPosts = (token: string, cursor?: string | null) => {
  const params = new URLSearchParams();
  if (cursor) params.set("cursor", cursor);
  const qs = params.toString();
  return apiRequest<CursorPage<CommunityPost>>(`/v1/community/posts/mine${qs ? `?${qs}` : ""}`, { token });
};
/** Posts a buyer question: a QUESTION post with no photo or product tags. Writes need a token. */
export const createCommunityQuestion = (token: string, body: string) =>
  apiRequest<{ id: string }>("/v1/community/posts", {
    method: "POST",
    token,
    body: { kind: "QUESTION", body, photoMediaId: null, productIds: [] },
  });
export interface CommentView { id: string; authorName: string; body: string; mine: boolean; createdAt: string }
export interface NewPost { kind: PostKind; body: string; photoMediaId: string | null; productIds: string[] }
export type ReportReason = "SPAM" | "ABUSE" | "FAKE" | "PERSONAL_INFO" | "OTHER";

const auth = (token: string) => ({ token });
const postPath = (id: string) => `/v1/community/posts/${encodeURIComponent(id)}`;

export const getPost = (token: string | null, id: string) =>
  apiRequest<CommunityPost>(postPath(id), { token: token ?? undefined });
export const listComments = (token: string | null, id: string) =>
  apiRequest<CursorPage<CommentView>>(`${postPath(id)}/comments`, { token: token ?? undefined });
export const createPost = (token: string, body: NewPost) =>
  apiRequest<CreatedPost>("/v1/community/posts", { method: "POST", body, ...auth(token) });
export const addComment = (token: string, id: string, body: string) =>
  apiRequest<CreatedComment>(`${postPath(id)}/comments`, { method: "POST", body: { body }, ...auth(token) });
/** Verified purchases, newest first. The server decides what earns points; this only lists them. */
export const listTagCandidates = (token: string) =>
  apiRequest<PurchasedProduct[]>("/v1/community/tag-candidates", auth(token));
export const setLiked = (token: string, id: string, liked: boolean) =>
  apiRequest<void>(`${postPath(id)}/like`, { method: liked ? "PUT" : "DELETE", ...auth(token) });
export const setSaved = (token: string, id: string, saved: boolean) =>
  apiRequest<void>(`${postPath(id)}/save`, { method: saved ? "PUT" : "DELETE", ...auth(token) });
export const reportPost = (token: string, id: string, reason: ReportReason) =>
  apiRequest<void>(`${postPath(id)}/reports`, { method: "POST", body: { reason }, ...auth(token) });
export const setAuthorBlocked = (token: string, id: string, blocked: boolean) =>
  apiRequest<void>(`${postPath(id)}/author-block`, { method: blocked ? "PUT" : "DELETE", ...auth(token) });
