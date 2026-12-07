/** Media upload pipeline: presigned S3 PUT, worker re-encode, owner-scoped URLs. */
@ApplicationModule(allowedDependencies = {"shared"})
package com.kovil.media;

import org.springframework.modulith.ApplicationModule;
