/** Module boundary: other modules reach community only through its {@code api} package. */
@ApplicationModule(allowedDependencies = {"shared", "translation :: api", "audit", "user :: api"})
package com.kovil.community;

import org.springframework.modulith.ApplicationModule;
