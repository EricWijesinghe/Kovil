/** A home banner photo. Banners without a licensed photo are not listed. */
export interface HomeBanner {
  readonly id: string;
  readonly uri: string;
}

// shortcut: no licensed banner photos in the repo yet, so the banner row stays hidden, add entries with real photos to show it, upgrade when the owner supplies the set.
export const HOME_BANNERS: readonly HomeBanner[] = [];

/** "1 / 12" style position for the banner counter. */
export const bannerIndicator = (index: number, total: number): string => `${index + 1} / ${total}`;
