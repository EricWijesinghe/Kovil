package com.kovil.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.CryptoProperties;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class DeviceIdsTest {

  private final DeviceIds devices = new DeviceIds(TestFixtures.blindIndex());

  @Test
  void issuedIdVerifiesToItsOwnBareId() {
    String issued = devices.issue();

    assertThat(devices.verify(issued)).isPresent();
    assertThat(devices.verify(issued).get())
        .isEqualTo(issued.substring(0, issued.lastIndexOf('.')));
  }

  @Test
  void tamperedOrUnsignedValuesDoNotVerify() {
    String issued = devices.issue();
    String tampered =
        issued.substring(0, issued.indexOf('.'))
            + "x."
            + issued.substring(issued.lastIndexOf('.') + 1);

    assertThat(devices.verify(tampered)).isEmpty();
    assertThat(devices.verify("device-1")).isEmpty();
    assertThat(devices.verify(".abc")).isEmpty();
    assertThat(devices.verify(null)).isEmpty();
  }

  @Test
  void signatureFromAnotherKeyDoesNotVerify() {
    String otherKey = Base64.getEncoder().encodeToString(new byte[32]).replace('A', 'B');
    DeviceIds other = new DeviceIds(new BlindIndex(new CryptoProperties(otherKey, otherKey)));

    assertThat(devices.verify(other.issue())).isEmpty();
  }
}
