package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyChannel;
import java.util.Optional;

/** Decrypted contact points. Push has no device-token registry yet, so it resolves to empty. */
record Recipient(String phone, String email, String locale) {

  Optional<String> addressFor(NotifyChannel channel) {
    String address =
        switch (channel) {
          case SMS -> phone;
          case EMAIL -> email;
          case PUSH -> null;
        };
    return Optional.ofNullable(address);
  }
}
