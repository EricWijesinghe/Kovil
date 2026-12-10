/** Module boundary: other modules reach community only through its {@code api} package. */
@ApplicationModule(
    allowedDependencies = {
      "shared",
      "translation :: api",
      "media :: api",
      "review :: api",
      "audit",
      "user :: api",
      "trust :: api"
    })
package com.kovil.community;

import org.springframework.modulith.ApplicationModule;
