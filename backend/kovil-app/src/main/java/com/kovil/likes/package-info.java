/** Module boundary: other modules reach this one only through its {@code api} package. */
@ApplicationModule(
    allowedDependencies = {
      "catalog :: api",
      "notify :: api",
      "inventory :: api",
      "trust :: api",
      "shared"
    })
package com.kovil.likes;

import org.springframework.modulith.ApplicationModule;
