/**
 * Cross-cutting value types (ids, money). Open: every module may use its packages; holds no
 * business logic.
 */
@ApplicationModule(type = ApplicationModule.Type.OPEN)
package com.kovil.shared;

import org.springframework.modulith.ApplicationModule;
