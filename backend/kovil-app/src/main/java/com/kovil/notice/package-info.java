/** Consumer and seller notices (A-23): admin publishing, auto-translation and seller AlimTalk. */
@ApplicationModule(
    allowedDependencies = {"shared", "audit", "translation::api", "notify::api", "user::api"})
package com.kovil.notice;

import org.springframework.modulith.ApplicationModule;
