package com.kovil.rbac;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.seller.api.SellerApproved;
import com.kovil.shared.security.Role;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerGrantListenerTest {

  @Test
  void approvalGrantsSellerRoleToApplicant() {
    RoleRepository roles = mock(RoleRepository.class);

    new SellerGrantListener(roles).onSellerApproved(new SellerApproved(UUID.randomUUID(), 42L));

    verify(roles).grant(eq(42L), eq(Role.SELLER), any());
  }
}
