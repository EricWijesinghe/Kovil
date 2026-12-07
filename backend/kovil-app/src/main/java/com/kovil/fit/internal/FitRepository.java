package com.kovil.fit.internal;

import com.kovil.fit.internal.SizeRecommender.FitCounts;
import com.kovil.shared.crypto.BodyMetricCipher;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** JdbcClient access to fit profile, usual sizes, and the size/fit inputs. All parameterized. */
@Repository
class FitRepository {

  /** Similar buyers: height and weight bands within one band of the caller's (5 cm / 5 kg each). */
  static final int BAND_TOLERANCE = 1;

  private final JdbcClient jdbc;

  FitRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  Optional<FitProfileRow> findProfile(long userId) {
    return jdbc.sql(
            "SELECT user_id, body_opt_in, height_enc, weight_enc, body_shape"
                + " FROM fit_profile WHERE user_id = :uid")
        .param("uid", userId)
        .query(FitProfileRow.class)
        .optional();
  }

  void upsertProfile(long userId, boolean optIn, byte[] height, byte[] weight, String shape) {
    jdbc.sql(
            "INSERT INTO fit_profile (user_id, body_opt_in, height_enc, weight_enc, body_shape,"
                + " updated_at) VALUES (:uid, :optIn, :height, :weight, :shape, now())"
                + " ON CONFLICT (user_id) DO UPDATE SET body_opt_in = EXCLUDED.body_opt_in,"
                + " height_enc = EXCLUDED.height_enc, weight_enc = EXCLUDED.weight_enc,"
                + " body_shape = EXCLUDED.body_shape, updated_at = now()")
        .param("uid", userId)
        .param("optIn", optIn)
        .param("height", height)
        .param("weight", weight)
        .param("shape", shape)
        .update();
  }

  void deleteProfile(long userId) {
    jdbc.sql("DELETE FROM fit_profile WHERE user_id = :uid").param("uid", userId).update();
  }

  List<UsualSizeRow> findUsualSizes(long userId) {
    return jdbc.sql(
            "SELECT c.slug AS slug, u.size FROM fit_usual_size u"
                + " JOIN categories c ON c.id = u.category_id WHERE u.user_id = :uid")
        .param("uid", userId)
        .query(UsualSizeRow.class)
        .list();
  }

  Optional<String> findUsualSize(long userId, long categoryId) {
    return jdbc.sql("SELECT size FROM fit_usual_size WHERE user_id = :uid AND category_id = :cid")
        .param("uid", userId)
        .param("cid", categoryId)
        .query(String.class)
        .optional();
  }

  void deleteUsualSizes(long userId) {
    jdbc.sql("DELETE FROM fit_usual_size WHERE user_id = :uid").param("uid", userId).update();
  }

  /** Returns 0 when the slug matches no category, so the caller can reject it. */
  int insertUsualSize(long userId, String slug, String size) {
    return jdbc.sql(
            "INSERT INTO fit_usual_size (user_id, category_id, size)"
                + " SELECT :uid, id, :size FROM categories WHERE slug = :slug")
        .param("uid", userId)
        .param("size", size)
        .param("slug", slug)
        .update();
  }

  Optional<ProductRef> findLiveProduct(UUID publicId) {
    return jdbc.sql(
            "SELECT id, category_id FROM products" + " WHERE public_id = :pid AND status = 'LIVE'")
        .param("pid", publicId)
        .query(ProductRef.class)
        .optional();
  }

  List<String> chartSizes(long productId) {
    return jdbc.sql("SELECT size FROM size_chart WHERE product_id = :pid ORDER BY sort, id")
        .param("pid", productId)
        .query(String.class)
        .list();
  }

  /** Published reviews with fit votes from buyers whose body metrics are close to the caller's. */
  FitCounts similarBuyerFits(long productId, int heightCm, int weightKg) {
    return jdbc.sql(
            "SELECT count(*) AS total,"
                + " count(*) FILTER (WHERE fit = 'TRUE_TO_SIZE') AS true_to_size,"
                + " count(*) FILTER (WHERE fit = 'SMALL') AS small,"
                + " count(*) FILTER (WHERE fit = 'LARGE') AS large"
                + " FROM review WHERE product_id = :pid AND status = 'PUBLISHED'"
                + " AND body_opt_in AND fit IS NOT NULL"
                + " AND height_band BETWEEN :hMin AND :hMax"
                + " AND weight_band BETWEEN :wMin AND :wMax")
        .param("pid", productId)
        .param("hMin", BodyMetricCipher.band(heightCm) - BAND_TOLERANCE)
        .param("hMax", BodyMetricCipher.band(heightCm) + BAND_TOLERANCE)
        .param("wMin", BodyMetricCipher.band(weightKg) - BAND_TOLERANCE)
        .param("wMax", BodyMetricCipher.band(weightKg) + BAND_TOLERANCE)
        .query(FitCounts.class)
        .single();
  }
}
