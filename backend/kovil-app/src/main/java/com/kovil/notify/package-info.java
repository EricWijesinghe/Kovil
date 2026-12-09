/** Module boundary: other modules reach this one only through its {@code api} package. */
@ApplicationModule(
    allowedDependencies = {
      "auth :: api",
      "catalog :: api",
      "order :: api",
      "payment :: api",
      "settlement :: api",
      "shared",
      "system :: api",
      "user :: api"
    })
package com.kovil.notify;

import org.springframework.modulith.ApplicationModule;
