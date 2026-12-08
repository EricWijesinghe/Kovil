package com.kovil.auth.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * First-run DEVELOPER account. Blank email disables the bootstrap. Not a secret: the account still
 * signs in with its own credentials.
 */
@ConfigurationProperties("kovil.bootstrap.developer")
public record DeveloperBootstrapProperties(String email, String displayName) {}
