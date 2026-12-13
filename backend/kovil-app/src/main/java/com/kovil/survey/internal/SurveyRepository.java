package com.kovil.survey.internal;

import com.kovil.survey.api.SurveyDtos.StyleSurveyView;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Style survey SQL. Parameterized JdbcClient only. Lists are stored comma-joined. */
@Repository
class SurveyRepository {

  private static final String SEPARATOR = ",";

  private final JdbcClient jdbc;

  SurveyRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** Inserts or replaces the member's answers. Returns true only when the row was created. */
  boolean upsert(long userId, StyleSurveyView a) {
    return jdbc.sql(
            "INSERT INTO style_survey (user_id, styles, categories, size_system, size,"
                + " budget_min_krw, budget_max_krw, waist, height_cm)"
                + " VALUES (:user, :styles, :categories, :system, :size, :min, :max, :waist,"
                + " :height)"
                + " ON CONFLICT (user_id) DO UPDATE SET styles = EXCLUDED.styles,"
                + " categories = EXCLUDED.categories, size_system = EXCLUDED.size_system,"
                + " size = EXCLUDED.size, budget_min_krw = EXCLUDED.budget_min_krw,"
                + " budget_max_krw = EXCLUDED.budget_max_krw, waist = EXCLUDED.waist,"
                + " height_cm = EXCLUDED.height_cm, updated_at = now()"
                + " RETURNING (xmax = 0)")
        .param("user", userId)
        .param("styles", String.join(SEPARATOR, a.styles()))
        .param("categories", String.join(SEPARATOR, a.categories()))
        .param("system", a.sizeSystem(), Types.VARCHAR)
        .param("size", a.size(), Types.VARCHAR)
        .param("min", a.budgetMinKrw(), Types.BIGINT)
        .param("max", a.budgetMaxKrw(), Types.BIGINT)
        .param("waist", a.waist(), Types.VARCHAR)
        .param("height", a.heightCm(), Types.INTEGER)
        .query(Boolean.class)
        .single();
  }

  Optional<StyleSurveyView> find(long userId) {
    return jdbc.sql(
            "SELECT styles, categories, size_system, size, budget_min_krw, budget_max_krw,"
                + " waist, height_cm FROM style_survey WHERE user_id = :user")
        .param("user", userId)
        .query(
            (rs, n) ->
                new StyleSurveyView(
                    split(rs.getString("styles")),
                    split(rs.getString("categories")),
                    rs.getString("size_system"),
                    rs.getString("size"),
                    (Long) rs.getObject("budget_min_krw"),
                    (Long) rs.getObject("budget_max_krw"),
                    rs.getString("waist"),
                    (Integer) rs.getObject("height_cm")))
        .optional();
  }

  /** Stores the skip once; repeated skips are no-ops. */
  void recordSkip(long userId) {
    jdbc.sql(
            "INSERT INTO style_survey_skip (user_id) VALUES (:user)"
                + " ON CONFLICT (user_id) DO NOTHING")
        .param("user", userId)
        .update();
  }

  boolean isSkipped(long userId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM style_survey_skip WHERE user_id = :user)")
        .param("user", userId)
        .query(Boolean.class)
        .single();
  }

  private static List<String> split(String joined) {
    return joined.isEmpty() ? List.of() : List.of(joined.split(SEPARATOR));
  }
}
