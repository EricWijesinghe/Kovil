/** Benefits policy summary: this month's coupon and points cost against commission revenue. */
@ApplicationModule(
    allowedDependencies = {"shared", "system", "translation::api", "settlement::api"})
package com.kovil.benefits;

import org.springframework.modulith.ApplicationModule;
