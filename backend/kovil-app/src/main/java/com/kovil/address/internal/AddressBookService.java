package com.kovil.address.internal;

import com.kovil.address.api.AddressDtos.AddressRequest;
import com.kovil.address.api.AddressDtos.AddressView;
import com.kovil.shared.id.Ids;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Owner-scoped address book. PII is sealed on write and opened only for the owner's own reads. */
@Service
public class AddressBookService {

  private final AddressRepository repository;
  private final AddressCrypto crypto;

  AddressBookService(AddressRepository repository, AddressCrypto crypto) {
    this.repository = repository;
    this.crypto = crypto;
  }

  public List<AddressView> list(long userId) {
    return repository.findByUser(userId).stream().map(this::view).toList();
  }

  public AddressView get(long userId, UUID id) {
    return view(owned(userId, id));
  }

  @Transactional
  public AddressView create(long userId, AddressRequest request) {
    AddressValidator.checkAddress(request);
    repository.lockUser(userId);
    long count = repository.countByUser(userId);
    if (count >= AddressValidator.MAX_ADDRESSES) {
      throw AddressErrors.limitReached(AddressValidator.MAX_ADDRESSES);
    }
    boolean makeDefault = request.isDefault() || count == 0;
    if (makeDefault) {
      repository.clearDefault(userId);
    }
    UUID id = Ids.newUuidV7();
    repository.insert(userId, id, fields(request, makeDefault));
    return view(id, request, makeDefault);
  }

  @Transactional
  public AddressView update(long userId, UUID id, AddressRequest request) {
    AddressValidator.checkAddress(request);
    owned(userId, id);
    repository.lockUser(userId);
    if (request.isDefault()) {
      repository.clearDefault(userId);
    }
    repository.update(id, userId, fields(request, request.isDefault()));
    return view(id, request, request.isDefault());
  }

  @Transactional
  public void delete(long userId, UUID id) {
    if (repository.delete(id, userId) == 0) {
      throw AddressErrors.notFound();
    }
  }

  private AddressRow owned(long userId, UUID id) {
    return repository.findOwned(id, userId).orElseThrow(AddressErrors::notFound);
  }

  private AddressFields fields(AddressRequest r, boolean makeDefault) {
    return new AddressFields(
        r.countryCode(),
        crypto.seal(r.recipient()),
        crypto.seal(r.phone()),
        crypto.seal(r.roadAddressKo()),
        crypto.seal(r.roadAddressEn()),
        crypto.seal(r.detail()),
        r.postalCode(),
        makeDefault);
  }

  /** Built from the request just written, so a write does not need a read-back. */
  private static AddressView view(UUID id, AddressRequest r, boolean isDefault) {
    return new AddressView(
        id,
        r.recipient(),
        r.phone(),
        r.countryCode(),
        r.postalCode(),
        r.roadAddressKo(),
        r.roadAddressEn(),
        r.detail(),
        isDefault);
  }

  private AddressView view(AddressRow row) {
    return new AddressView(
        row.publicId(),
        crypto.open(row.recipientEnc()),
        crypto.open(row.phoneEnc()),
        row.countryCode(),
        row.postalCode(),
        crypto.open(row.roadKoEnc()),
        crypto.open(row.roadEnEnc()),
        crypto.open(row.detailEnc()),
        row.isDefault());
  }
}
