/** Prototype pcardA small line "디어민 · 11:10": shop name and the Seoul registration time (HH:MM). */
export function shopTimeLine(shopName: string, submittedAt: string): string {
  const time = new Intl.DateTimeFormat("en-GB", { timeZone: "Asia/Seoul", hour: "2-digit", minute: "2-digit", hour12: false }).format(new Date(submittedAt));
  return shopName ? `${shopName} · ${time}` : time;
}

export interface TodayFilters {
  readonly category?: string;
  readonly seller?: string;
}

/** Query params for the review list: blank selects ("전체") are not sent. */
export const todayFilterParams = (f: TodayFilters): TodayFilters => ({
  ...(f.category ? { category: f.category } : {}),
  ...(f.seller ? { seller: f.seller } : {}),
});
