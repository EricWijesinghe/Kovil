package com.kovil.returns.internal;

import com.kovil.returns.api.ReturnStatus;
import com.kovil.returns.api.SellerClaimQuery;
import java.util.Arrays;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
class OpenSellerClaimCounter implements SellerClaimQuery {

  private static final List<String> OPEN =
      Arrays.stream(ReturnStatus.values()).filter(ReturnStatus::isOpen).map(Enum::name).toList();

  private final JdbcClient jdbc;

  OpenSellerClaimCounter(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public long openCount(long sellerId) {
    return jdbc.sql(
            "SELECT COUNT(*) FROM return_request WHERE seller_id = :seller AND status IN (:open)")
        .param("seller", sellerId)
        .param("open", OPEN)
        .query(Long.class)
        .single();
  }
}
