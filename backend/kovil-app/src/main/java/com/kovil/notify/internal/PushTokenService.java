package com.kovil.notify.internal;

import com.kovil.notify.api.PushTokenDtos.Registration;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registers and revokes the caller's push tokens. Callers pass the authenticated user id only. */
@Service
public class PushTokenService {

  private final DeviceTokenRepository devices;

  PushTokenService(DeviceTokenRepository devices) {
    this.devices = devices;
  }

  @Transactional
  public long register(long userId, Registration body) {
    return devices.upsert(userId, body.platform(), body.token(), body.locale());
  }

  @Transactional
  public void revoke(long userId, long id) {
    devices.revoke(userId, id);
  }
}
