package com.kovil.rbac;

import com.kovil.shared.error.ProblemException;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Resolves what a user may do for a seller: the approved owner (all representative grants) or a
 * staff member (the grants of their staff role). Other modules check permissions through here.
 */
@Service
public class SellerAccess {

  public static final String OWNER = "OWNER";

  /** The seller the caller acts for, the caller's role there, and the permission strings it grants. */
  public record Access(long sellerUserId, String role, Set<String> permissions) {}

  private final SellerStaffRepository repo;

  SellerAccess(SellerStaffRepository repo) {
    this.repo = repo;
  }

  public Optional<Access> resolve(long userId) {
    if (repo.isOwner(userId)) {
      return Optional.of(
          new Access(userId, OWNER, SellerStaffRole.REPRESENTATIVE.permissions()));
    }
    return repo.membershipOf(userId)
        .map(m -> new Access(m.sellerUserId(), m.role().name(), m.role().permissions()));
  }

  /** Returns the seller id when the caller holds the permission; otherwise 403. */
  public long requireSeller(long userId, String permission) {
    Access access =
        resolve(userId).orElseThrow(() -> ProblemException.forbidden("not a seller account"));
    if (!access.permissions().contains(permission)) {
      throw ProblemException.forbidden("seller permission required");
    }
    return access.sellerUserId();
  }
}
