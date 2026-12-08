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

/** The caller's own posts, including hidden ones so moderation is visible. */
export const listMyPosts = (token: string, cursor?: string | null) => {
  const params = new URLSearchParams();
  if (cursor) params.set("cursor", cursor);
  const qs = params.toString();
  return apiRequest<CursorPage<CommunityPost>>(`/v1/community/posts/mine${qs ? `?${qs}` : ""}`, { token });
};
