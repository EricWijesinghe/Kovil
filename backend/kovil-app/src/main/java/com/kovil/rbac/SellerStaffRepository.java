package com.kovil.rbac;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class SellerStaffRepository {

  /** A user's seller membership: the seller they work for and their staff role. */
  record Membership(long sellerUserId, SellerStaffRole role) {}

  private final JdbcClient jdbc;

  SellerStaffRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /**
   * The approved-seller entity: approval creates seller_profiles; only APPROVED sellers hold staff
   * rights.
   */
  boolean isOwner(long userId) {
    return jdbc.sql(
            "SELECT EXISTS (SELECT 1 FROM seller_profiles WHERE user_id = :u AND status = 'APPROVED')")
        .param("u", userId)
        .query(Boolean.class)
        .single();
  }

  /**
   * The store a staff member works for, only while that store can trade: approved profile, active
   * owner account, no active selling/account suspension, no completed withdrawal, and the staff
   * account itself active. A suspended or withdrawn seller's staff resolve to no membership.
   */
  Optional<Membership> membershipOf(long staffUserId) {
    return jdbc.sql(
            """
            SELECT s.seller_user_id, s.staff_role
            FROM seller_staff s
            JOIN seller_profiles sp ON sp.user_id = s.seller_user_id AND sp.status = 'APPROVED'
            JOIN users owner ON owner.id = s.seller_user_id AND owner.status = 'ACTIVE'
            JOIN users staff ON staff.id = s.staff_user_id AND staff.status = 'ACTIVE'
            WHERE s.staff_user_id = :u
              AND NOT EXISTS (
                SELECT 1 FROM trust_sanction t
                WHERE t.subject_user_id = s.seller_user_id AND t.status = 'ACTIVE'
                  AND t.kind IN ('SELLING_SUSPENSION', 'ACCOUNT_SUSPENSION')
                  AND t.starts_at <= now() AND (t.expires_at IS NULL OR t.expires_at > now()))
              AND NOT EXISTS (
                SELECT 1 FROM seller_withdrawal w
                WHERE w.seller_id = s.seller_user_id AND w.status = 'COMPLETED')
            """)
        .param("u", staffUserId)
        .query(
            (rs, row) ->
                new Membership(
                    rs.getLong("seller_user_id"),
                    SellerStaffRole.valueOf(rs.getString("staff_role"))))
        .optional();
  }

  Optional<Long> activeUserIdByPhone(String phone) {
    return jdbc.sql("SELECT id FROM users WHERE phone = :p AND status = 'ACTIVE'")
        .param("p", phone)
        .query(Long.class)
        .optional();
  }

  List<SellerStaffMember> membersOf(long sellerUserId) {
    return jdbc.sql(
            "SELECT s.public_id, s.staff_role, u.display_name, u.phone FROM seller_staff s"
                + " JOIN users u ON u.id = s.staff_user_id"
                + " WHERE s.seller_user_id = :s ORDER BY s.created_at, s.id")
        .param("s", sellerUserId)
        .query(
            (rs, row) ->
                new SellerStaffMember(
                    rs.getObject("public_id", UUID.class),
                    SellerStaffRole.valueOf(rs.getString("staff_role")),
                    rs.getString("display_name"),
                    mask(rs.getString("phone"))))
        .list();
  }

  UUID insert(long sellerUserId, long staffUserId, SellerStaffRole role, long grantedBy) {
    return jdbc.sql(
            "INSERT INTO seller_staff (seller_user_id, staff_user_id, staff_role, granted_by)"
                + " VALUES (:s, :u, :r, :g) RETURNING public_id")
        .param("s", sellerUserId)
        .param("u", staffUserId)
        .param("r", role.name())
        .param("g", grantedBy)
        .query(UUID.class)
        .single();
  }

  /** Scoped to the seller, so one seller can never touch another seller's staff row. */
  boolean updateRole(UUID publicId, long sellerUserId, SellerStaffRole role) {
    return jdbc.sql(
                "UPDATE seller_staff SET staff_role = :r WHERE public_id = :p AND seller_user_id = :s")
            .param("r", role.name())
            .param("p", publicId)
            .param("s", sellerUserId)
            .update()
        > 0;
  }

  boolean delete(UUID publicId, long sellerUserId) {
    return jdbc.sql("DELETE FROM seller_staff WHERE public_id = :p AND seller_user_id = :s")
            .param("p", publicId)
            .param("s", sellerUserId)
            .update()
        > 0;
  }

  static String mask(String phone) {
    if (phone == null || phone.length() <= 4) {
      return "****";
    }
    return "*".repeat(phone.length() - 4) + phone.substring(phone.length() - 4);
  }
}
