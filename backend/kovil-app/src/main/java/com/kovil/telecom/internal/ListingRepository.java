package com.kovil.telecom.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** SQL for telecom listings. Visa types travel as CSV; NULL means any visa. */
@Repository
class ListingRepository {

  private static final String SELECT =
      """
      SELECT l.id, l.partner_id, p.code AS partner_code, p.name AS partner_name, l.sku,
             l.product_kind, l.title, l.data_mb, l.validity_days, l.price_krw,
             l.activation_minutes, array_to_string(l.allowed_visa_types, ',') AS allowed_visa_csv,
             l.min_stay_days, l.arc_required, l.commission_krw, l.cpa_cap_krw,
             p.enabled AS partner_enabled, l.active
        FROM telecom_listing l
        JOIN telecom_partner p ON p.id = l.partner_id
      """;
  private static final String INSERT =
      """
      INSERT INTO telecom_listing (id, partner_id, sku, product_kind, title, data_mb, validity_days,
                                   price_krw, activation_minutes, allowed_visa_types, min_stay_days,
                                   arc_required, commission_krw, cpa_cap_krw, active)
      VALUES (:id, :partner, :sku, :kind, :title, :dataMb, :validity, :price, :activation,
              string_to_array(NULLIF(CAST(:visas AS TEXT), ''), ','), :minStay, :arc, :commission, :cap, false)
      """;

  private final JdbcClient jdbc;

  ListingRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<ListingRow> findPublic() {
    return jdbc.sql(SELECT + " WHERE l.active AND p.enabled ORDER BY l.price_krw")
        .query(ListingRow.class)
        .list();
  }

  Optional<ListingRow> findById(UUID id) {
    return jdbc.sql(SELECT + " WHERE l.id = :id")
        .param("id", id)
        .query(ListingRow.class)
        .optional();
  }

  void insert(UUID id, UUID partnerId, NewListing listing) {
    jdbc.sql(INSERT)
        .param("id", id)
        .param("partner", partnerId)
        .param("sku", listing.sku())
        .param("kind", listing.productKind())
        .param("title", listing.title())
        .param("dataMb", listing.dataMb())
        .param("validity", listing.validityDays())
        .param("price", listing.priceKrw())
        .param("activation", listing.activationMinutes())
        .param("visas", listing.allowedVisaCsv())
        .param("minStay", listing.minStayDays())
        .param("arc", listing.arcRequired())
        .param("commission", listing.commissionKrw())
        .param("cap", listing.cpaCapKrw())
        .update();
  }

  void setActive(UUID id, boolean active) {
    jdbc.sql("UPDATE telecom_listing SET active = :active WHERE id = :id")
        .param("active", active)
        .param("id", id)
        .update();
  }

  /** Values already validated by the admin service. */
  record NewListing(
      String sku,
      String productKind,
      String title,
      Integer dataMb,
      int validityDays,
      long priceKrw,
      int activationMinutes,
      String allowedVisaCsv,
      int minStayDays,
      boolean arcRequired,
      long commissionKrw,
      long cpaCapKrw) {}
}
