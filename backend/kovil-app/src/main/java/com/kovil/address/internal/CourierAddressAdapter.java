package com.kovil.address.internal;

import com.kovil.address.api.AddressDtos.AddressView;
import com.kovil.address.api.CourierAddressPort;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class CourierAddressAdapter implements CourierAddressPort {

  private final AddressBookService book;

  CourierAddressAdapter(AddressBookService book) {
    this.book = book;
  }

  @Override
  public CourierAddress courierAddress(long buyerId, UUID addressId) {
    AddressView view = book.get(buyerId, addressId);
    // shortcut: foreign addresses have no Korean road address and export blank; upgrade with an
    // English courier template.
    String road = view.roadAddressKo() == null ? "" : view.roadAddressKo();
    return new CourierAddress(
        view.recipient(), view.phone(), view.postalCode(), road, view.detail());
  }
}
