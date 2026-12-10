/** Module boundary: newcomer kit bundles. Other modules reach this one only through {@code api}. */
@ApplicationModule(allowedDependencies = {"shared", "trust :: api"})
package com.kovil.bundle;

import org.springframework.modulith.ApplicationModule;
