package com.kovil.rbac;

import static com.kovil.shared.security.Permissions.SELLER_STAFF_MANAGE;

import com.kovil.shared.error.ProblemException;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Staff invitations and role changes for a seller. Only seller:staff:manage holders may act. An
 * invitation is pending until the invitee accepts; only accepted memberships hold permissions.
 */
@Service
public class SellerStaffService {

  private static final Pattern E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");

  private final SellerStaffRepository repo;
  private final SellerAccess access;

  SellerStaffService(SellerStaffRepository repo, SellerAccess access) {
    this.repo = repo;
    this.access = access;
  }

  public List<SellerStaffMember> list(long actorId) {
    return repo.membersOf(access.requireSeller(actorId, SELLER_STAFF_MANAGE));
  }

  /** Invites an existing active account by phone as pending. Returns the invitation's public id. */
  public UUID invite(long actorId, String phone, SellerStaffRole role) {
    long sellerId = access.requireSeller(actorId, SELLER_STAFF_MANAGE);
    if (phone == null || !E164.matcher(phone).matches()) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "phone must be E.164");
    }
    long target =
        repo.activeUserIdByPhone(phone)
            .orElseThrow(() -> ProblemException.notFound("no active account for that phone"));
    if (target == sellerId || repo.isOwner(target)) {
      throw ProblemException.conflict("SELLER_STAFF_IS_OWNER", "account already owns a seller");
    }
    if (repo.hasAnyMembership(target)) {
      throw ProblemException.conflict("SELLER_STAFF_EXISTS", "account is already seller staff");
    }
    return repo.insert(sellerId, target, role, actorId);
  }

  /** Invitations waiting for the caller to accept or decline. */
  public List<PendingInvitation> myInvitations(long userId) {
    return repo.pendingInvitationsOf(userId);
  }

  public void acceptInvitation(long userId) {
    if (!repo.acceptInvitation(userId)) {
      throw ProblemException.notFound("no pending invitation");
    }
  }

  public void declineInvitation(long userId) {
    if (!repo.declineInvitation(userId)) {
      throw ProblemException.notFound("no pending invitation");
    }
  }

  public void changeRole(long actorId, UUID publicId, SellerStaffRole role) {
    long sellerId = access.requireSeller(actorId, SELLER_STAFF_MANAGE);
    if (!repo.updateRole(publicId, sellerId, role)) {
      throw ProblemException.notFound("staff member not found");
    }
  }

  public void remove(long actorId, UUID publicId) {
    long sellerId = access.requireSeller(actorId, SELLER_STAFF_MANAGE);
    if (!repo.delete(publicId, sellerId)) {
      throw ProblemException.notFound("staff member not found");
    }
  }
}
