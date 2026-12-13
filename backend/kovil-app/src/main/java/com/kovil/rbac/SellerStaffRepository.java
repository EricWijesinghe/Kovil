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

  /** The active (accepted) membership only: a pending invitation grants no permissions. */
  Optional<Membership> membershipOf(long staffUserId) {
    return jdbc.sql(
            "SELECT seller_user_id, staff_role FROM seller_staff"
                + " WHERE staff_user_id = :u AND accepted_at IS NOT NULL")
        .param("u", staffUserId)
        .query(
            (rs, row) ->
                new Membership(
                    rs.getLong("seller_user_id"),
                    SellerStaffRole.valueOf(rs.getString("staff_role"))))
        .optional();
  }

  /** True for an active or pending membership, so one account holds one invitation at a time. */
  boolean hasAnyMembership(long staffUserId) {
    return jdbc.sql("SELECT EXISTS (SELECT 1 FROM seller_staff WHERE staff_user_id = :u)")
        .param("u", staffUserId)
        .query(Boolean.class)
        .single();
  }

  List<PendingInvitation> pendingInvitationsOf(long staffUserId) {
    return jdbc.sql(
            "SELECT s.public_id, s.staff_role, p.shop_name FROM seller_staff s"
                + " JOIN seller_profiles p ON p.user_id = s.seller_user_id"
                + " WHERE s.staff_user_id = :u AND s.accepted_at IS NULL ORDER BY s.created_at")
        .param("u", staffUserId)
        .query(
            (rs, row) ->
                new PendingInvitation(
                    rs.getObject("public_id", UUID.class),
                    rs.getString("shop_name"),
                    SellerStaffRole.valueOf(rs.getString("staff_role"))))
        .list();
  }

  boolean acceptInvitation(long staffUserId) {
    return jdbc.sql(
                "UPDATE seller_staff SET accepted_at = now()"
                    + " WHERE staff_user_id = :u AND accepted_at IS NULL")
            .param("u", staffUserId)
            .update()
        > 0;
  }

  boolean declineInvitation(long staffUserId) {
    return jdbc.sql("DELETE FROM seller_staff WHERE staff_user_id = :u AND accepted_at IS NULL")
            .param("u", staffUserId)
            .update()
        > 0;
  }

  Optional<Long> activeUserIdByPhone(String phone) {
    return jdbc.sql("SELECT id FROM users WHERE phone = :p AND status = 'ACTIVE'")
        .param("p", phone)
        .query(Long.class)
        .optional();
  }

  List<SellerStaffMember> membersOf(long sellerUserId) {
    return jdbc.sql(
            "SELECT s.public_id, s.staff_role, u.display_name, u.phone,"
                + " s.accepted_at IS NOT NULL AS accepted FROM seller_staff s"
                + " JOIN users u ON u.id = s.staff_user_id"
                + " WHERE s.seller_user_id = :s ORDER BY s.created_at, s.id")
        .param("s", sellerUserId)
        .query(
            (rs, row) ->
                new SellerStaffMember(
                    rs.getObject("public_id", UUID.class),
                    SellerStaffRole.valueOf(rs.getString("staff_role")),
                    rs.getString("display_name"),
                    mask(rs.getString("phone")),
                    rs.getBoolean("accepted")))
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
