package com.kovil.rbac;

import com.kovil.seller.api.SellerApproved;
import com.kovil.shared.security.Role;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Applies the SELLER grant in the same transaction as the approval that creates the profile. */
@Component
class SellerGrantListener {

  private final RoleRepository roles;

  SellerGrantListener(RoleRepository roles) {
    this.roles = roles;
  }

  @EventListener
  void onSellerApproved(SellerApproved event) {
    roles.grant(event.userId(), Role.SELLER, null);
  }
}
