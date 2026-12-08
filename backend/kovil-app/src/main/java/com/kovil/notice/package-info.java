/**
 * Staff-written consumer and seller notices (A-23). Consumer text is translated through the
 * translation port.
 */
@org.springframework.modulith.ApplicationModule(
    allowedDependencies = {"shared", "audit", "translation"})
package com.kovil.notice;
