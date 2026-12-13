package com.kovil.catalog.api;

import java.util.regex.Pattern;

/**
 * SQL predicate for the S-31 exposure limit (BR-28): after three sold-out warnings a seller's new
 * products stay out of buyer-facing lists, search and the feed for 14 days. "New" means created at
 * or after the block started; products that were live before keep their exposure, and a direct
 * product link still opens. The ledger lives in seller_penalty (seller module); every buyer-facing
 * product list appends this one fragment so the rule stays in one place.
 */
public final class ExposureBlockSql {

  private static final Pattern ALIAS = Pattern.compile("[a-z_][a-z0-9_]{0,30}");

  private ExposureBlockSql() {}

  /** " AND NOT EXISTS (...)" for a products row aliased as {@code productAlias}. */
  public static String notHidden(String productAlias) {
    if (productAlias == null || !ALIAS.matcher(productAlias).matches()) {
      throw new IllegalArgumentException("product alias must be a plain SQL identifier");
    }
    String p = productAlias;
    return " AND NOT EXISTS (SELECT 1 FROM seller_penalty xb"
        + " WHERE xb.seller_user_id = "
        + p
        + ".seller_id AND xb.kind = 'EXPOSURE_BLOCK' AND xb.expires_at > now()"
        + " AND "
        + p
        + ".created_at >= xb.created_at)";
  }
}
