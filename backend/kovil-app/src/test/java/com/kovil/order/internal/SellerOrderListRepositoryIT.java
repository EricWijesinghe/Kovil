package com.kovil.order.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.order.api.OrderDtos.SellerOrderCounts;
import com.kovil.order.internal.SellerOrderListRepository.ListRow;
import com.kovil.testing.PostgresIntegrationTest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Needs Docker (CI). Seller order list filters, store dispatch days and tab counts. */
class SellerOrderListRepositoryIT extends PostgresIntegrationTest {

  private static JdbcClient jdbc;
  private static SellerOrderListRepository repo;

  @BeforeAll
  static void migrate() {
    Flyway.configure()
        .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
        .locations("classpath:db/migration")
        .load()
        .migrate();
    jdbc =
        JdbcClient.create(
            new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
    repo = new SellerOrderListRepository(jdbc);
  }

  @Test
  void filtersByStatusAndSearchAndCountsTabs() {
    long seller = user();
    long otherSeller = user();
    String paidNo = group(seller, "PAID");
    group(seller, "PAID");
    group(seller, "SHIPPED");
    group(otherSeller, "PAID");

    List<ListRow> paid = repo.page(seller, SellerOrderListFilter.of("PAID", null, null), null, 50);
    List<ListRow> searched =
        repo.page(seller, SellerOrderListFilter.of(null, null, paidNo), null, 50);
    SellerOrderCounts counts = repo.counts(seller);

    assertThat(paid).hasSize(2).allMatch(r -> r.group().sellerId() == seller);
    assertThat(paid)
        .allMatch(r -> r.dispatchDays() == SellerOrderListRepository.DEFAULT_DISPATCH_DAYS);
    assertThat(searched).extracting(ListRow::orderNo).containsExactly(paidNo);
    assertThat(counts.paid()).isEqualTo(2);
    assertThat(counts.shipped()).isEqualTo(1);
    assertThat(counts.preparing()).isZero();
  }

  @Test
  void sinceExcludesOlderGroups() {
    long seller = user();
    group(seller, "PAID");

    List<ListRow> future =
        repo.page(
            seller,
            SellerOrderListFilter.of(null, Instant.now().plusSeconds(3600).toString(), null),
            null,
            50);

    assertThat(future).isEmpty();
  }

  private static String group(long seller, String status) {
    UUID orderId = UUID.randomUUID();
    String orderNo = "IT-" + orderId.toString().substring(0, 8);
    jdbc.sql(
            """
            INSERT INTO orders (id, order_no, buyer_id, address_id, status, items_krw, total_krw,
                                reservation_expires_at, paid_at)
            VALUES (:id, :no, :buyer, :addr, 'PAID', 1000, 1000, now(), now())
            """)
        .param("id", orderId)
        .param("no", orderNo)
        .param("buyer", user())
        .param("addr", UUID.randomUUID())
        .update();
    jdbc.sql(
            """
            INSERT INTO seller_orders (id, order_id, seller_id, status, subtotal_krw, fee_krw, payable_krw)
            VALUES (:id, :o, :seller, :status, 1000, 0, 1000)
            """)
        .param("id", UUID.randomUUID())
        .param("o", orderId)
        .param("seller", seller)
        .param("status", status)
        .update();
    return orderNo;
  }

  private static long user() {
    return jdbc.sql("INSERT INTO users (phone) VALUES (:p) RETURNING id")
        .param(
            "p", "+8210" + Math.floorMod(UUID.randomUUID().getMostSignificantBits(), 100_000_000L))
        .query(Long.class)
        .single();
  }
}
