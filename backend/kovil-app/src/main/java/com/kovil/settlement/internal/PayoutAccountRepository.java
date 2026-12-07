package com.kovil.settlement.internal;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class PayoutAccountRepository {

  record AccountRow(long userId, String bankCode, byte[] accountEnc, String last4, Instant setAt) {}

  private final JdbcClient jdbc;

  PayoutAccountRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** A changed account restarts the 24 h hold, so set_at moves on every upsert. */
  void upsert(long userId, String bankCode, byte[] accountEnc, String last4, Instant now) {
    jdbc.sql(
            """
            INSERT INTO seller_payout_account
                (user_id, bank_code, account_enc, account_last4, set_at, updated_at)
            VALUES (:u, :b, :e, :l, :t, :t)
            ON CONFLICT (user_id) DO UPDATE SET bank_code = EXCLUDED.bank_code,
                account_enc = EXCLUDED.account_enc, account_last4 = EXCLUDED.account_last4,
                set_at = EXCLUDED.set_at, updated_at = EXCLUDED.updated_at""")
        .param("u", userId)
        .param("b", bankCode)
        .param("e", accountEnc)
        .param("l", last4)
        .param("t", Timestamp.from(now))
        .update();
  }

  Optional<AccountRow> find(long userId) {
    return jdbc.sql(
            "SELECT user_id, bank_code, account_enc, account_last4, set_at"
                + " FROM seller_payout_account WHERE user_id = :u")
        .param("u", userId)
        .query(
            (rs, n) ->
                new AccountRow(
                    rs.getLong("user_id"),
                    rs.getString("bank_code"),
                    rs.getBytes("account_enc"),
                    rs.getString("account_last4"),
                    rs.getTimestamp("set_at").toInstant()))
        .optional();
  }
}
