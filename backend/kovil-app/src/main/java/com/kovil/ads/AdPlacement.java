package com.kovil.ads;

/**
 * Where an ad can render (07-growth A1.1). Fixed slots sell a flat price; auctioned slots charge
 * per click.
 */
public enum AdPlacement {
  HOME_BANNER(false),
  CATEGORY_BANNER(false),
  SEARCH_BANNER(false),
  CAMPAIGN_LANDING(false),
  SELLER_PROMOTION(true),
  SPONSORED_PRODUCT(true),
  SPONSORED_CATEGORY(true);

  private final boolean auctioned;

  AdPlacement(boolean auctioned) {
    this.auctioned = auctioned;
  }

  /** Auctioned placements rank by bid times predicted CTR and charge the second price. */
  public boolean auctioned() {
    return auctioned;
  }
}
