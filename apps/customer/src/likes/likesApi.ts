import { apiRequest } from "../api/client";

export interface LikeState {
  productId: string;
  liked: boolean;
  likeCount: number;
}
export interface FollowState {
  shopId: string;
  following: boolean;
  followerCount: number;
}
export interface LikedProduct {
  productId: string;
  title: string;
  priceKrw: number;
  status: string;
  likeCount: number;
  likedAt: string;
  compareAtKrw: number | null;
  thumbnailUrl: string | null;
  soldOut: boolean;
}
export interface FollowedShop {
  shopId: string;
  shopName: string;
  followerCount: number;
  followedAt: string;
}
export interface FeedItem {
  productId: string;
  title: string;
  priceKrw: number;
  shopId: string;
  shopName: string;
}
export interface CursorPage<T> {
  items: T[];
  nextCursor: string | null;
}

const page = (cursor?: string | null) => (cursor ? `?cursor=${encodeURIComponent(cursor)}` : "");

export const getLikeState = (token: string, productId: string) =>
  apiRequest<LikeState>(`/v1/me/likes/${productId}`, { token });

export const setLiked = (token: string, productId: string, liked: boolean) =>
  apiRequest<void>(`/v1/me/likes/${productId}`, { method: liked ? "PUT" : "DELETE", token });

export const listLiked = (token: string, cursor?: string | null) =>
  apiRequest<CursorPage<LikedProduct>>(`/v1/me/likes${page(cursor)}`, { token });

/** Wishlist size for the profile counter. */
export const getLikeCount = (token: string) =>
  apiRequest<{ count: number }>("/v1/me/likes/count", { token }).then((r) => r.count);

export const getFollowState = (token: string, shopId: string) =>
  apiRequest<FollowState>(`/v1/me/follows/${shopId}`, { token });

export const setFollowing = (token: string, shopId: string, following: boolean) =>
  apiRequest<void>(`/v1/me/follows/${shopId}`, { method: following ? "PUT" : "DELETE", token });

export const listFollowed = (token: string, cursor?: string | null) =>
  apiRequest<CursorPage<FollowedShop>>(`/v1/me/follows${page(cursor)}`, { token });

export const listFollowFeed = (token: string, cursor?: string | null) =>
  apiRequest<CursorPage<FeedItem>>(`/v1/me/follows/feed${page(cursor)}`, { token });

export interface StockAlertState {
  productId: string;
  subscribed: boolean;
}

export const getStockAlert = (token: string, productId: string) =>
  apiRequest<StockAlertState>(`/v1/me/stock-alerts/${productId}`, { token });

export const setStockAlert = (token: string, productId: string, on: boolean) =>
  apiRequest<void>(`/v1/me/stock-alerts/${productId}`, { method: on ? "PUT" : "DELETE", token });
