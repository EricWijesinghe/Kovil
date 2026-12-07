/** Module boundary: other modules reach this one only through its {@code api} package. */
@ApplicationModule(allowedDependencies = {"catalog :: api", "notify :: api", "shared"})
package com.kovil.priceprotect;

import org.springframework.modulith.ApplicationModule;
