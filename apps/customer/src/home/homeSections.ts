/** Home layout rules (prototype c-home, c-home-guest; DF P2-1). */
export const TOP_GRID = 6;
export const BANNER_MAX = 12;

export interface HomeSectionKeys {
  top: string;
  bottom: string;
}

/** Members: Picked for you → Trending OOTD → More for you. Guests: Trending now → Trending OOTD → New this week. */
export function homeSections(member: boolean): HomeSectionKeys {
  return member
    ? { top: "homeHw.pickedForYou", bottom: "homeHw.moreForYou" }
    : { top: "homeHw.trendingNow", bottom: "homeHw.newThisWeek" };
}

export function splitFeed<T>(items: readonly T[]): { top: T[]; rest: T[] } {
  return { top: items.slice(0, TOP_GRID), rest: items.slice(TOP_GRID) };
}

export interface BannerPhoto {
  productId: string;
  uri: string;
}

/** Photo banner slides: real photos only, never a text fallback; empty means the banner is hidden. */
export function bannerPhotos(items: readonly { id: string; thumbnailUrl?: string | undefined }[]): BannerPhoto[] {
  return items
    .filter((p) => typeof p.thumbnailUrl === "string" && p.thumbnailUrl.length > 0)
    .slice(0, BANNER_MAX)
    .map((p) => ({ productId: p.id, uri: p.thumbnailUrl as string }));
}
