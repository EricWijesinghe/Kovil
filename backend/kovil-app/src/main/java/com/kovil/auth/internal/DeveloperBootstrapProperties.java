package com.kovil.auth.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * First-run DEVELOPER account. The bootstrap is armed only when {@code token} is set (from Secrets
 * Manager, env KOVIL_BOOTSTRAP_DEVELOPER_TOKEN); unarmed in every environment by default. A blank
 * email also disarms it. The token is never stored in the repo or logged.
 */
@ConfigurationProperties("kovil.bootstrap.developer")
public record DeveloperBootstrapProperties(String email, String displayName, String token) {}
