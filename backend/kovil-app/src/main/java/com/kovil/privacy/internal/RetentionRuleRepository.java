package com.kovil.privacy.internal;

import com.kovil.privacy.api.PrivacyDtos.RetentionRuleView;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class RetentionRuleRepository {

  private final JdbcClient jdbc;

  public RetentionRuleRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  public List<RetentionRuleView> all() {
    return jdbc.sql(
            "SELECT category, retain_months, legal_basis, description FROM retention_rule"
                + " ORDER BY category")
        .query(
            (rs, n) ->
                new RetentionRuleView(
                    rs.getString("category"),
                    rs.getInt("retain_months"),
                    rs.getString("legal_basis"),
                    rs.getString("description")))
        .list();
  }

  /** Longest retention among transactional records (everything except access logs). */
  public int longestTransactionMonths() {
    return jdbc.sql(
            "SELECT COALESCE(MAX(retain_months), 0) FROM retention_rule"
                + " WHERE category <> 'ACCESS_LOG'")
        .query(Integer.class)
        .single();
  }
}
