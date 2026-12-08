package com.kovil.system.ops;

import java.util.OptionalLong;
import org.springframework.stereotype.Component;

/** Default until client install telemetry exists. Reports "not measured", never zero. */
@Component
class NoTelemetryInstallSource implements InstallVersionSource {

  @Override
  public OptionalLong countBelow(String platform, String version) {
    return OptionalLong.empty();
  }
}
