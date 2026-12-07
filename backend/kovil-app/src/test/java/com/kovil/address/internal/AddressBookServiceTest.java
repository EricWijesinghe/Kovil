package com.kovil.address.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.address.api.AddressDtos.AddressRequest;
import com.kovil.address.api.AddressDtos.AddressView;
import com.kovil.shared.crypto.CryptoProperties;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.crypto.LocalDataKeyProvider;
import com.kovil.shared.web.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

class AddressBookServiceTest {

  private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);

  private AddressRepository repository;
  private AddressCrypto crypto;
  private AddressBookService service;

  @BeforeEach
  void setUp() {
    repository = mock(AddressRepository.class);
    CryptoProperties props = new CryptoProperties(KEY, KEY);
    FieldCipher cipher = new FieldCipher(new LocalDataKeyProvider(props));
    crypto = new AddressCrypto(cipher);
    service = new AddressBookService(repository, crypto);
  }

  @Test
  void createSealsPiiAndFirstAddressBecomesDefault() {
    when(repository.countByUser(1L)).thenReturn(0L);
    ArgumentCaptor<AddressFields> fields = ArgumentCaptor.forClass(AddressFields.class);

    service.create(1L, krRequest(false));

    verify(repository).insert(eq(1L), any(), fields.capture());
    assertThat(fields.getValue().isDefault()).isTrue();
    assertThat(fields.getValue().recipientEnc())
        .isNotEqualTo("홍길동".getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void createRefusesTwentyFirst() {
    when(repository.countByUser(1L)).thenReturn((long) AddressValidator.MAX_ADDRESSES);

    assertThatThrownBy(() -> service.create(1L, krRequest(false)))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT));
  }

  @Test
  void otherUsersAddressIsNotFound() {
    UUID id = UUID.randomUUID();
    when(repository.findOwned(id, 2L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.get(2L, id))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.NOT_FOUND));
  }

  @Test
  void readBackDecryptsOwnerValues() {
    UUID id = UUID.randomUUID();
    AddressFields f =
        new AddressFields(
            "KR",
            crypto.seal("홍길동"),
            crypto.seal("+821012345678"),
            crypto.seal("서울 테헤란로 1"),
            null,
            crypto.seal("101호"),
            "06200",
            false);
    when(repository.findOwned(id, 1L)).thenReturn(Optional.of(row(id, f)));

    AddressView view = service.get(1L, id);

    assertThat(view.recipient()).isEqualTo("홍길동");
    assertThat(view.phone()).isEqualTo("+821012345678");
    assertThat(view.roadAddressKo()).isEqualTo("서울 테헤란로 1");
    assertThat(view.isDefault()).isFalse();
  }

  private static AddressRequest krRequest(boolean isDefault) {
    return new AddressRequest(
        "홍길동", "+821012345678", "KR", "06200", "서울 테헤란로 1", null, "101호", isDefault);
  }

  private static AddressRow row(UUID id, AddressFields f) {
    return new AddressRow(
        1L,
        id,
        1L,
        f.countryCode(),
        f.recipientEnc(),
        f.phoneEnc(),
        f.roadKoEnc(),
        f.roadEnEnc(),
        f.detailEnc(),
        f.postalCode(),
        f.isDefault());
  }
}
