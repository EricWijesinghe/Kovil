import { apiRequest } from "../api/client";

export type PostKind = "OOTD" | "QUESTION";

export interface ProductTag { productId: string; title: string; priceKrw: number }
export interface CommunityPost {
  id: string;
  kind: PostKind;
  authorName: string;
  body: string;
  photoKey: string | null;
  products: ProductTag[];
  likeCount: number;
  commentCount: number;
  likedByMe: boolean;
  savedByMe: boolean;
  mine: boolean;
  createdAt: string;
}
export interface CursorPage<T> { items: T[]; nextCursor: string | null }

/** Guests pass a null token: the feed is public, writes are not. */
export const listPosts = (token: string | null, kind: PostKind, cursor?: string | null) => {
  const params = new URLSearchParams({ kind });
  if (cursor) params.set("cursor", cursor);
  return apiRequest<CursorPage<CommunityPost>>(`/v1/community/posts?${params.toString()}`, { token: token ?? undefined });
};

/** Posts a buyer question: a QUESTION post with no photo or product tags. Writes need a token. */
export const createCommunityQuestion = (token: string, body: string) =>
  apiRequest<{ id: string }>("/v1/community/posts", {
    method: "POST",
    token,
    body: { kind: "QUESTION", body, photoKey: null, productIds: [] },
  });
