package com.kovil.address.api;

import java.util.UUID;

/**
 * Buyer address in the form a courier label prints. Owner-scoped: other owners' ids fail as
 * NOT_FOUND.
 */
public interface CourierAddressPort {

  CourierAddress courierAddress(long buyerId, UUID addressId);

  /** {@code roadAddress} is the Korean road address; empty for foreign addresses. */
  record CourierAddress(
      String recipient, String phone, String postalCode, String roadAddress, String detail) {}
}
