/** Module boundary: other modules reach this one only through its {@code api} package. */
@ApplicationModule(
    allowedDependencies = {
      "catalog :: api",
      "notify :: api",
      "order :: api",
      "settlement :: api",
      "shared"
    })
package com.kovil.priceprotect;

import org.springframework.modulith.ApplicationModule;
