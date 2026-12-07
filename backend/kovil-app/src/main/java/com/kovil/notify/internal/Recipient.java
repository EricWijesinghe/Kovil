package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyChannel;
import java.util.Optional;

/** Decrypted contact points. Push is not here: it fans out to {@code user_device_token} rows. */
record Recipient(String phone, String email, String locale) {

  Optional<String> addressFor(NotifyChannel channel) {
    String address =
        switch (channel) {
          case SMS, ALIMTALK -> phone;
          case EMAIL -> email;
          case PUSH -> null;
        };
    return Optional.ofNullable(address);
  }
}
