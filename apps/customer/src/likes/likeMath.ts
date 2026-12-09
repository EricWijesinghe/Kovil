import type { ProductSummary } from "../api/types";
import type { LikedProduct } from "./likesApi";

/** Optimistic counter update for the heart. Never drops below zero. */
export function toggledCount(count: number, liked: boolean): number {
  return Math.max(count + (liked ? 1 : -1), 0);
}

/** A wishlisted product is on sale when it is live and its compare-at price is above the price. */
export function isOnSale(p: { status: string; priceKrw: number; compareAtKrw: number | null }): boolean {
  return p.status === "LIVE" && p.compareAtKrw !== null && p.compareAtKrw > p.priceKrw;
}

/** Wishlist tile: a sold-out or removed product greys out; the photo is the first product image. */
export function toWishTile(p: LikedProduct): ProductSummary & { soldOut: boolean } {
  return {
    id: p.productId,
    title: p.title,
    brand: "",
    priceKrw: p.priceKrw,
    compareAtKrw: p.compareAtKrw ?? undefined,
    thumbnailUrl: p.thumbnailUrl ?? "",
    soldOut: p.soldOut || p.status !== "LIVE",
  };
}
