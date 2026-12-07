package com.kovil.privacy.internal;

import com.kovil.privacy.api.PrivacyDtos.TransferView;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/** 국외이전 register (PIPA art. 28-8). Disclosure is recorded by staff with a contract reference. */
@Service
public class TransferRegister {

  public static final String AI_VENDOR = "AWS Bedrock (Claude, Global cross-region)";

  private final JdbcClient jdbc;
  private final Clock clock;

  public TransferRegister(JdbcClient jdbc, Clock clock) {
    this.jdbc = jdbc;
    this.clock = clock;
  }

  public List<TransferView> list() {
    return jdbc.sql(
            """
            SELECT vendor, purpose, destination, data_items, disclosed, disclosed_at
              FROM cross_border_transfer ORDER BY vendor
            """)
        .query(
            (rs, n) ->
                new TransferView(
                    rs.getString("vendor"),
                    rs.getString("purpose"),
                    rs.getString("destination"),
                    rs.getString("data_items"),
                    rs.getBoolean("disclosed"),
                    toInstant(rs.getTimestamp("disclosed_at"))))
        .list();
  }

  public boolean crossRegionAiAllowed() {
    return jdbc.sql("SELECT disclosed FROM cross_border_transfer WHERE vendor = :vendor")
        .param("vendor", AI_VENDOR)
        .query(Boolean.class)
        .optional()
        .orElse(false);
  }

  public void disclose(String vendor, String contractRef) {
    Instant now = clock.instant();
    int updated =
        jdbc.sql(
                """
                UPDATE cross_border_transfer
                   SET disclosed = TRUE, disclosed_at = :now, contract_ref = :ref
                 WHERE vendor = :vendor AND NOT disclosed
                """)
            .param("now", Timestamp.from(now))
            .param("ref", contractRef)
            .param("vendor", vendor)
            .update();
    if (updated == 0) {
      throw new ApiException(
          HttpStatus.CONFLICT, ErrorCode.VALIDATION_FAILED, "Vendor unknown or already disclosed");
    }
  }

  private static Instant toInstant(Timestamp ts) {
    return ts == null ? null : ts.toInstant();
  }
}
